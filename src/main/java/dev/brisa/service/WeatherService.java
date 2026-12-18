package dev.brisa.service;

import dev.brisa.data.AirQualityClient;
import dev.brisa.data.Coordinates;
import dev.brisa.data.JdkHttpTransport;
import dev.brisa.data.OpenMeteoClient;
import dev.brisa.domain.AirQuality;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.Location;
import dev.brisa.util.AppDirs;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/// Loads weather for a location with a cache-first, network-second, stale-fallback strategy:
///
/// 1. A cached response younger than the TTL is used as-is (unless a refresh is forced).
/// 2. Otherwise the network is queried and the response cached.
/// 3. If the network fails, an expired cached response is returned and marked stale.
///
/// Air quality is optional: its failure never fails the whole load.
public final class WeatherService implements AutoCloseable {

    public static final Duration DEFAULT_TTL = Duration.ofMinutes(15);

    private static final System.Logger LOG = System.getLogger(WeatherService.class.getName());

    private final OpenMeteoClient forecastClient;
    private final AirQualityClient airQualityClient;
    private final ResponseCache cache;
    private final Clock clock;
    private final Duration ttl;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public WeatherService(OpenMeteoClient forecastClient, AirQualityClient airQualityClient,
                          ResponseCache cache, Clock clock, Duration ttl) {
        this.forecastClient = Objects.requireNonNull(forecastClient);
        this.airQualityClient = Objects.requireNonNull(airQualityClient);
        this.cache = Objects.requireNonNull(cache);
        this.clock = Objects.requireNonNull(clock);
        this.ttl = Objects.requireNonNull(ttl);
    }

    /// Production wiring: real HTTP, platform cache directory, system clock.
    public static WeatherService createDefault() {
        var transport = new JdkHttpTransport();
        var clock = Clock.systemUTC();
        return new WeatherService(
            new OpenMeteoClient(transport),
            new AirQualityClient(transport),
            new ResponseCache(AppDirs.current().cache().resolve("responses"), clock),
            clock,
            DEFAULT_TTL);
    }

    /// Loads weather on a virtual thread. The future completes off the FX thread;
    /// callers hop back with `Platform.runLater`.
    public CompletableFuture<Weather> loadAsync(Location location, boolean forceRefresh) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return load(location, forceRefresh);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, executor);
    }

    /// Blocking load. Throws only if the forecast can be obtained neither from
    /// the network nor from the cache.
    public Weather load(Location location, boolean forceRefresh) throws IOException {
        var forecast = obtain(
            key("forecast", location),
            () -> forecastClient.fetchRaw(location),
            raw -> OpenMeteoClient.parse(raw, location),
            forceRefresh);

        Optional<AirQuality> airQuality;
        try {
            airQuality = Optional.of(obtain(
                key("air", location),
                () -> airQualityClient.fetchRaw(location),
                AirQualityClient::parse,
                forceRefresh).value());
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Air quality unavailable for " + location.name() + ": " + e.getMessage());
            airQuality = Optional.empty();
        }

        return new Weather(forecast.value(), airQuality, forecast.fetchedAt(), forecast.stale());
    }

    private record Obtained<T>(T value, Instant fetchedAt, boolean stale) {}

    @FunctionalInterface
    private interface Fetch {
        String get() throws IOException;
    }

    @FunctionalInterface
    private interface Parse<T> {
        T apply(String raw) throws IOException;
    }

    private <T> Obtained<T> obtain(String key, Fetch fetch, Parse<T> parse, boolean force) throws IOException {
        var cached = cache.read(key);

        if (!force && cached.isPresent() && isFresh(cached.get().savedAt())) {
            try {
                return new Obtained<>(parse.apply(cached.get().body()), cached.get().savedAt(), false);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Discarding unreadable cache entry " + key);
                cache.delete(key);
                cached = Optional.empty();
            }
        }

        try {
            String raw = fetch.get();
            T value = parse.apply(raw);
            writeQuietly(key, raw);
            return new Obtained<>(value, clock.instant(), false);
        } catch (IOException networkError) {
            if (cached.isPresent()) {
                try {
                    var entry = cached.get();
                    return new Obtained<>(parse.apply(entry.body()), entry.savedAt(), true);
                } catch (IOException cacheError) {
                    networkError.addSuppressed(cacheError);
                }
            }
            throw networkError;
        }
    }

    private boolean isFresh(Instant savedAt) {
        Instant now = clock.instant();
        return !savedAt.isAfter(now) && Duration.between(savedAt, now).compareTo(ttl) < 0;
    }

    private void writeQuietly(String key, String raw) {
        try {
            cache.write(key, raw);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not write cache entry " + key + ": " + e.getMessage());
        }
    }

    static String key(String kind, Location location) {
        return kind + "_" + Coordinates.format(location.latitude()) + "_" + Coordinates.format(location.longitude());
    }

    /// Stops background loads without waiting for them: in-flight requests are
    /// interrupted, so closing never blocks the caller (e.g. app shutdown on the FX thread).
    @Override
    public void close() {
        executor.shutdownNow();
    }
}
