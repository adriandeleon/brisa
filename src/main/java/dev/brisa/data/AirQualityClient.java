package dev.brisa.data;

import dev.brisa.domain.AirQuality;
import dev.brisa.domain.Location;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Objects;

/// Client for the Open-Meteo air-quality API.
public final class AirQualityClient {

    public static final URI DEFAULT_BASE = URI.create("https://air-quality-api.open-meteo.com/v1/air-quality");

    static final String CURRENT = "us_aqi,european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide";
    static final String HOURLY = "us_aqi,european_aqi";
    static final int FORECAST_DAYS = 5;

    private final HttpTransport transport;
    private final URI base;

    public AirQualityClient(HttpTransport transport) {
        this(transport, DEFAULT_BASE);
    }

    public AirQualityClient(HttpTransport transport, URI base) {
        this.transport = Objects.requireNonNull(transport);
        this.base = Objects.requireNonNull(base);
    }

    public URI uri(Location location) {
        return URI.create(base + "?latitude=" + Coordinates.format(location.latitude())
            + "&longitude=" + Coordinates.format(location.longitude())
            + "&current=" + CURRENT
            + "&hourly=" + HOURLY
            + "&timezone=auto"
            + "&forecast_days=" + FORECAST_DAYS);
    }

    public String fetchRaw(Location location) throws IOException {
        var response = transport.get(uri(location));
        Json.read(response);
        return response.body();
    }

    public AirQuality fetch(Location location) throws IOException {
        return parse(fetchRaw(location));
    }

    public static AirQuality parse(String json) throws WeatherApiException {
        JsonNode root = Json.parse(json);
        JsonNode c = root.path("current");
        JsonNode h = root.path("hourly");
        JsonNode times = h.path("time");

        var hourly = new ArrayList<AirQuality.Reading>(times.size());
        for (int i = 0; i < times.size(); i++) {
            hourly.add(new AirQuality.Reading(
                Json.dateTime(times.path(i)),
                Json.number(h, "us_aqi", i),
                Json.number(h, "european_aqi", i)));
        }

        return new AirQuality(
            Json.dateTime(c.path("time")),
            Json.number(c, "us_aqi"),
            Json.number(c, "european_aqi"),
            Json.number(c, "pm2_5"),
            Json.number(c, "pm10"),
            Json.number(c, "ozone"),
            Json.number(c, "nitrogen_dioxide"),
            hourly);
    }
}
