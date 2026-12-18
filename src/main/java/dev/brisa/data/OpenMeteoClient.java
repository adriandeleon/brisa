package dev.brisa.data;

import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.HourlyForecast;
import dev.brisa.domain.Location;
import dev.brisa.domain.WeatherCode;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// Client for the Open-Meteo forecast API.
///
/// Fetching and parsing are separate so the raw response can be cached on disk
/// and re-parsed later. Values are always requested in metric units; conversion
/// happens at display time.
public final class OpenMeteoClient {

    public static final URI DEFAULT_BASE = URI.create("https://api.open-meteo.com/v1/forecast");
    public static final int FORECAST_DAYS = 10;

    static final String CURRENT = String.join(",",
        "temperature_2m", "relative_humidity_2m", "apparent_temperature", "dew_point_2m",
        "is_day", "precipitation", "weather_code", "cloud_cover", "pressure_msl",
        "wind_speed_10m", "wind_direction_10m", "wind_gusts_10m", "uv_index", "visibility");

    static final String HOURLY = String.join(",",
        "temperature_2m", "apparent_temperature", "relative_humidity_2m",
        "precipitation_probability", "precipitation", "weather_code",
        "wind_speed_10m", "wind_direction_10m", "uv_index", "is_day");

    static final String DAILY = String.join(",",
        "weather_code", "temperature_2m_max", "temperature_2m_min", "sunrise", "sunset",
        "uv_index_max", "precipitation_sum", "precipitation_probability_max",
        "wind_speed_10m_max", "wind_gusts_10m_max", "wind_direction_10m_dominant");

    private final HttpTransport transport;
    private final URI base;

    public OpenMeteoClient(HttpTransport transport) {
        this(transport, DEFAULT_BASE);
    }

    public OpenMeteoClient(HttpTransport transport, URI base) {
        this.transport = Objects.requireNonNull(transport);
        this.base = Objects.requireNonNull(base);
    }

    public URI uri(Location location) {
        return URI.create(base + "?latitude=" + Coordinates.format(location.latitude())
            + "&longitude=" + Coordinates.format(location.longitude())
            + "&current=" + CURRENT
            + "&hourly=" + HOURLY
            + "&daily=" + DAILY
            + "&timezone=auto"
            + "&forecast_days=" + FORECAST_DAYS);
    }

    /// Fetches the raw JSON forecast, validating that it is not an error response.
    public String fetchRaw(Location location) throws IOException {
        var response = transport.get(uri(location));
        Json.read(response);
        return response.body();
    }

    public Forecast fetch(Location location) throws IOException {
        return parse(fetchRaw(location), location);
    }

    /// Parses a raw forecast response (fresh or cached).
    public static Forecast parse(String json, Location location) throws WeatherApiException {
        JsonNode root = Json.parse(json);
        ZoneId zone = zone(root, location);
        return new Forecast(
            location,
            zone,
            parseCurrent(root.path("current")),
            parseHourly(root.path("hourly")),
            parseDaily(root.path("daily")));
    }

    private static ZoneId zone(JsonNode root, Location location) {
        String id = root.path("timezone").asString("");
        if (id.isEmpty()) {
            return location.zone();
        }
        try {
            return ZoneId.of(id);
        } catch (DateTimeException e) {
            return location.zone();
        }
    }

    private static CurrentConditions parseCurrent(JsonNode c) throws WeatherApiException {
        return new CurrentConditions(
            Json.dateTime(c.path("time")),
            WeatherCode.of(Json.integer(c.path("weather_code"), -1)),
            Json.integer(c.path("is_day"), 1) == 1,
            Json.number(c, "temperature_2m"),
            Json.number(c, "apparent_temperature"),
            Json.number(c, "dew_point_2m"),
            Json.number(c, "relative_humidity_2m"),
            Json.number(c, "precipitation"),
            Json.number(c, "cloud_cover"),
            Json.number(c, "pressure_msl"),
            Json.number(c, "wind_speed_10m"),
            Json.number(c, "wind_direction_10m"),
            Json.number(c, "wind_gusts_10m"),
            Json.number(c, "uv_index"),
            Json.number(c, "visibility"));
    }

    private static List<HourlyForecast> parseHourly(JsonNode h) throws WeatherApiException {
        JsonNode times = h.path("time");
        var result = new ArrayList<HourlyForecast>(times.size());
        for (int i = 0; i < times.size(); i++) {
            result.add(new HourlyForecast(
                Json.dateTime(times.path(i)),
                WeatherCode.of(Json.integer(h.path("weather_code").path(i), -1)),
                Json.integer(h.path("is_day").path(i), 1) == 1,
                Json.number(h, "temperature_2m", i),
                Json.number(h, "apparent_temperature", i),
                Json.number(h, "relative_humidity_2m", i),
                Json.number(h, "precipitation_probability", i),
                Json.number(h, "precipitation", i),
                Json.number(h, "wind_speed_10m", i),
                Json.number(h, "wind_direction_10m", i),
                Json.number(h, "uv_index", i)));
        }
        return result;
    }

    private static List<DailyForecast> parseDaily(JsonNode d) throws WeatherApiException {
        JsonNode dates = d.path("time");
        var result = new ArrayList<DailyForecast>(dates.size());
        for (int i = 0; i < dates.size(); i++) {
            result.add(new DailyForecast(
                Json.date(dates.path(i)),
                WeatherCode.of(Json.integer(d.path("weather_code").path(i), -1)),
                Json.number(d, "temperature_2m_max", i),
                Json.number(d, "temperature_2m_min", i),
                Json.optionalDateTime(d.path("sunrise").path(i)),
                Json.optionalDateTime(d.path("sunset").path(i)),
                Json.number(d, "uv_index_max", i),
                Json.number(d, "precipitation_sum", i),
                Json.number(d, "precipitation_probability_max", i),
                Json.number(d, "wind_speed_10m_max", i),
                Json.number(d, "wind_gusts_10m_max", i),
                Json.number(d, "wind_direction_10m_dominant", i)));
        }
        return result;
    }
}
