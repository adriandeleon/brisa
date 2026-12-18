package dev.brisa.service;

import dev.brisa.data.AirQualityClient;
import dev.brisa.data.Fixtures;
import dev.brisa.data.HttpTransport;
import dev.brisa.data.OpenMeteoClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.brisa.data.Fixtures.MADRID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherServiceTest {

    private static final Instant T0 = Instant.parse("2026-12-17T10:00:00Z");

    @TempDir
    Path dir;

    private FakeTransport transport;
    private MutableClock clock;
    private WeatherService service;

    /// Serves recorded fixtures by host; can be switched offline or to fail one API.
    static final class FakeTransport implements HttpTransport {
        final AtomicInteger forecastCalls = new AtomicInteger();
        final AtomicInteger airCalls = new AtomicInteger();
        boolean offline;
        boolean airDown;
        String forecastBody = Fixtures.read("forecast-madrid.json");

        @Override
        public Response get(URI uri) throws IOException {
            if (offline) {
                throw new ConnectException("offline");
            }
            if (uri.getHost().startsWith("air-quality")) {
                airCalls.incrementAndGet();
                return airDown
                    ? new Response(503, "{\"error\":true,\"reason\":\"down\"}")
                    : new Response(200, Fixtures.read("air-quality-madrid.json"));
            }
            forecastCalls.incrementAndGet();
            return new Response(200, forecastBody);
        }
    }

    @BeforeEach
    void setUp() {
        transport = new FakeTransport();
        clock = new MutableClock(T0);
        service = new WeatherService(
            new OpenMeteoClient(transport),
            new AirQualityClient(transport),
            new ResponseCache(dir, clock),
            clock,
            Duration.ofMinutes(15));
    }

    @Test
    void firstLoadHitsNetworkAndCaches() throws Exception {
        var weather = service.load(MADRID, false);

        assertFalse(weather.stale());
        assertEquals(T0, weather.updatedAt());
        assertTrue(weather.airQuality().isPresent());
        assertEquals(1, transport.forecastCalls.get());
        assertEquals(1, transport.airCalls.get());
    }

    @Test
    void freshCacheAvoidsNetwork() throws Exception {
        service.load(MADRID, false);
        clock.advance(Duration.ofMinutes(10));

        var weather = service.load(MADRID, false);

        assertEquals(1, transport.forecastCalls.get());
        assertEquals(T0, weather.updatedAt());
    }

    @Test
    void expiredCacheRefetches() throws Exception {
        service.load(MADRID, false);
        clock.advance(Duration.ofMinutes(16));

        var weather = service.load(MADRID, false);

        assertEquals(2, transport.forecastCalls.get());
        assertEquals(T0.plus(Duration.ofMinutes(16)), weather.updatedAt());
    }

    @Test
    void forceRefreshBypassesFreshCache() throws Exception {
        service.load(MADRID, false);
        service.load(MADRID, true);
        assertEquals(2, transport.forecastCalls.get());
    }

    @Test
    void offlineFallsBackToStaleCache() throws Exception {
        service.load(MADRID, false);
        clock.advance(Duration.ofHours(3));
        transport.offline = true;

        var weather = service.load(MADRID, false);

        assertTrue(weather.stale());
        assertEquals(T0, weather.updatedAt());
        assertEquals(240, weather.forecast().hourly().size());
    }

    @Test
    void offlineWithoutCacheFails() {
        transport.offline = true;
        assertThrows(ConnectException.class, () -> service.load(MADRID, false));
    }

    @Test
    void airQualityOutageDoesNotFailForecast() throws Exception {
        transport.airDown = true;

        var weather = service.load(MADRID, false);

        assertTrue(weather.airQuality().isEmpty());
        assertFalse(weather.stale());
    }

    @Test
    void corruptCacheIsDiscardedAndRefetched() throws Exception {
        new ResponseCache(dir, clock).write(WeatherService.key("forecast", MADRID), "{not json");

        var weather = service.load(MADRID, false);

        assertFalse(weather.stale());
        assertEquals(1, transport.forecastCalls.get());
    }

    @Test
    void asyncLoadCompletes() throws Exception {
        var weather = service.loadAsync(MADRID, false).get();
        assertEquals("Madrid", weather.forecast().location().name());
    }
}
