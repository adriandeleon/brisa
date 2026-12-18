package dev.brisa.data;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/// JSON helpers for Open-Meteo responses, which use a columnar layout:
/// `{"hourly": {"time": [...], "temperature_2m": [...]}}`.
final class Json {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {}

    /// Validates the HTTP status and Open-Meteo's `{"error": true, "reason": ...}` body,
    /// then parses the body.
    static JsonNode read(HttpTransport.Response response) throws WeatherApiException {
        JsonNode root = parse(response.body());
        if (!response.isSuccess() || root.path("error").asBoolean(false)) {
            String reason = root.path("reason").asString("HTTP " + response.status());
            throw new WeatherApiException("Weather service error: " + reason);
        }
        return root;
    }

    static JsonNode parse(String body) throws WeatherApiException {
        try {
            return MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw new WeatherApiException("Malformed response from weather service", e);
        }
    }

    /// Element `i` of numeric column `field` in `block`, or `NaN` if absent or null.
    static double number(JsonNode block, String field, int i) {
        JsonNode node = block.path(field).path(i);
        return node.isNumber() ? node.doubleValue() : Double.NaN;
    }

    /// Numeric field of an object (e.g. `current`), or `NaN` if absent or null.
    static double number(JsonNode object, String field) {
        JsonNode node = object.path(field);
        return node.isNumber() ? node.doubleValue() : Double.NaN;
    }

    static int integer(JsonNode node, int fallback) {
        return node.isNumber() ? node.intValue() : fallback;
    }

    static LocalDateTime dateTime(JsonNode node) throws WeatherApiException {
        return optionalDateTime(node)
            .orElseThrow(() -> new WeatherApiException("Missing timestamp in weather response"));
    }

    static Optional<LocalDateTime> optionalDateTime(JsonNode node) throws WeatherApiException {
        if (!node.isString()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(node.stringValue()));
        } catch (DateTimeParseException e) {
            throw new WeatherApiException("Invalid timestamp: " + node.stringValue(), e);
        }
    }

    static LocalDate date(JsonNode node) throws WeatherApiException {
        try {
            return LocalDate.parse(node.stringValue(""));
        } catch (DateTimeParseException e) {
            throw new WeatherApiException("Invalid date: " + node, e);
        }
    }
}
