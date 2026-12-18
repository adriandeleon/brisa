package dev.brisa.data;

import dev.brisa.domain.WeatherCode;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static dev.brisa.data.Fixtures.MADRID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenMeteoClientTest {

    @Test
    void buildsMetricRequestWithLocalTimezone() {
        var uri = new OpenMeteoClient(_ -> null).uri(MADRID).toString();

        assertTrue(uri.startsWith("https://api.open-meteo.com/v1/forecast?latitude=40.4165&longitude=-3.7026"), uri);
        assertTrue(uri.contains("&timezone=auto"));
        assertTrue(uri.contains("&forecast_days=10"));
        assertTrue(uri.contains("&current=" + OpenMeteoClient.CURRENT));
        assertFalse(uri.contains("fahrenheit"), "units are converted locally, never requested");
    }

    @Test
    void parsesRecordedForecast() throws Exception {
        var forecast = OpenMeteoClient.parse(Fixtures.read("forecast-madrid.json"), MADRID);

        assertEquals(ZoneId.of("Europe/Madrid"), forecast.zone());
        assertEquals(240, forecast.hourly().size());
        assertEquals(10, forecast.daily().size());

        var now = forecast.current();
        assertEquals(LocalDateTime.of(2026, 12, 18, 1, 45), now.time());
        assertEquals(WeatherCode.OVERCAST, now.code());
        assertFalse(now.isDay());
        assertEquals(6.5, now.temperature());
        assertEquals(3.1, now.apparentTemperature());
        assertEquals(88, now.humidity());
        assertEquals(220, now.windDirection());
        assertEquals(21620, now.visibility());

        var today = forecast.daily().getFirst();
        assertEquals(LocalDate.of(2026, 12, 18), today.date());
        assertEquals(WeatherCode.RAIN_SLIGHT, today.code());
        assertEquals(11.0, today.temperatureMax());
        assertEquals(5.9, today.temperatureMin());
        assertEquals(LocalDateTime.of(2026, 12, 18, 8, 32), today.sunrise().orElseThrow());
        assertEquals(98, today.precipitationProbabilityMax());
    }

    @Test
    void slicesHourlyFromCurrentHour() throws Exception {
        var forecast = OpenMeteoClient.parse(Fixtures.read("forecast-madrid.json"), MADRID);

        var next = forecast.hourlyFrom(forecast.current().time(), 24);
        assertEquals(24, next.size());
        assertEquals(LocalDateTime.of(2026, 12, 18, 1, 0), next.getFirst().time());

        assertEquals(24, forecast.hourlyOn(LocalDate.of(2026, 12, 19)).size());
        assertEquals(LocalDate.of(2026, 12, 18), forecast.today().orElseThrow().date());
    }

    @Test
    void missingValuesBecomeNaNAndUnknownCode() throws Exception {
        String json = """
            {"timezone":"UTC",
             "current":{"time":"2026-01-01T00:00","temperature_2m":null,"weather_code":123},
             "hourly":{"time":["2026-01-01T00:00"],"temperature_2m":[null]},
             "daily":{"time":["2026-01-01"],"sunrise":[null],"sunset":[null]}}
            """;
        var forecast = OpenMeteoClient.parse(json, MADRID);

        assertTrue(Double.isNaN(forecast.current().temperature()));
        assertTrue(Double.isNaN(forecast.current().uvIndex()));
        assertEquals(WeatherCode.UNKNOWN, forecast.current().code());
        assertTrue(Double.isNaN(forecast.hourly().getFirst().temperature()));
        assertTrue(forecast.daily().getFirst().sunrise().isEmpty(), "polar night has no sunrise");
    }

    @Test
    void apiErrorCarriesReason() {
        var client = new OpenMeteoClient(_ -> new HttpTransport.Response(400, Fixtures.read("error-400.json")));

        var e = assertThrows(WeatherApiException.class, () -> client.fetchRaw(MADRID));
        assertTrue(e.getMessage().contains("Latitude must be in range"), e.getMessage());
    }

    @Test
    void malformedBodyIsWeatherApiException() {
        var client = new OpenMeteoClient(_ -> new HttpTransport.Response(502, "<html>Bad gateway</html>"));

        assertThrows(WeatherApiException.class, () -> client.fetchRaw(MADRID));
    }

    @Test
    void customBaseUriIsUsed() throws Exception {
        List<URI> seen = new ArrayList<>();
        var client = new OpenMeteoClient(uri -> {
            seen.add(uri);
            return new HttpTransport.Response(200, Fixtures.read("forecast-madrid.json"));
        }, URI.create("http://localhost:8080/v1/forecast"));

        client.fetch(MADRID);
        assertEquals("localhost", seen.getFirst().getHost());
    }
}
