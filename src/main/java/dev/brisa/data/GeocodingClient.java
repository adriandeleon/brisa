package dev.brisa.data;

import dev.brisa.domain.Location;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/// Client for the Open-Meteo geocoding (place search) API.
public final class GeocodingClient {

    public static final URI DEFAULT_BASE = URI.create("https://geocoding-api.open-meteo.com/v1/search");

    /// Open-Meteo returns nothing useful for one-character queries.
    static final int MIN_QUERY_LENGTH = 2;

    private final HttpTransport transport;
    private final URI base;

    public GeocodingClient(HttpTransport transport) {
        this(transport, DEFAULT_BASE);
    }

    public GeocodingClient(HttpTransport transport, URI base) {
        this.transport = Objects.requireNonNull(transport);
        this.base = Objects.requireNonNull(base);
    }

    public URI uri(String query, int count, Locale language) {
        String lang = language.getLanguage().isEmpty() ? "en" : language.getLanguage();
        return URI.create(base + "?name=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8)
            + "&count=" + count
            + "&language=" + lang
            + "&format=json");
    }

    /// Searches places by name. Returns an empty list for blank or too-short queries
    /// without making a request.
    public List<Location> search(String query, int count, Locale language) throws IOException {
        if (query == null || query.strip().length() < MIN_QUERY_LENGTH) {
            return List.of();
        }
        return parse(Json.read(transport.get(uri(query, count, language))));
    }

    static List<Location> parse(JsonNode root) {
        var results = new ArrayList<Location>();
        for (JsonNode r : root.path("results").values()) {
            if (!r.path("latitude").isNumber() || !r.path("longitude").isNumber()) {
                continue;
            }
            results.add(new Location(
                r.path("id").asLong(0),
                r.path("name").asString(""),
                r.path("admin1").asString(""),
                r.path("country").asString(""),
                r.path("country_code").asString(""),
                r.path("latitude").doubleValue(),
                r.path("longitude").doubleValue(),
                zone(r.path("timezone").asString(""))));
        }
        return List.copyOf(results);
    }

    private static ZoneId zone(String id) {
        try {
            return id.isEmpty() ? ZoneOffset.UTC : ZoneId.of(id);
        } catch (DateTimeException e) {
            return ZoneOffset.UTC;
        }
    }
}
