package dev.brisa.app;

import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.domain.UnitSystem;
import dev.brisa.domain.WeatherCode;
import dev.brisa.service.Weather;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrayControllerTest {

    static final Location OSLO = new Location(3143244, "Oslo", "Oslo", "Norway", "NO",
        59.91, 10.75, ZoneId.of("Europe/Oslo"));
    static final Location TOKYO = new Location(1850147, "Tokyo", "Tokyo", "Japan", "JP",
        35.69, 139.69, ZoneId.of("Asia/Tokyo"));
    static final UnitFormatter METRIC = new UnitFormatter(UnitSystem.METRIC, Locale.US);

    static Weather weather(Location place, double temperature) {
        var current = new CurrentConditions(LocalDateTime.of(2026, 12, 18, 10, 0), WeatherCode.of(3), true,
            temperature, temperature, 0, 80, 0, 100, 1013, 5, 180, 10, 1, 10_000);
        return new Weather(new Forecast(place, place.zone(), current, List.of(), List.of()),
            Optional.empty(), Instant.EPOCH, false);
    }

    @Test
    void statusLine() {
        assertEquals("Brisa · No place selected", TrayController.line(null, null, METRIC));
        assertEquals("Oslo · Loading…", TrayController.line(OSLO, null, METRIC));
        assertEquals("Oslo · Loading…", TrayController.line(OSLO, weather(TOKYO, 9), METRIC),
            "the previous place's weather isn't shown under the new name");
        assertEquals("Oslo · " + METRIC.temperature(-2.4) + " · Overcast",
            TrayController.line(OSLO, weather(OSLO, -2.4), METRIC));
    }
}
