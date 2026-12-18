package dev.brisa.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TimeFormatsTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 18, 14, 5);

    // CLDR separates the time and AM/PM with a narrow no-break space (U+202F).

    /// Localized templates fail lazily at format time if a locale can't resolve them.
    @ParameterizedTest
    @CsvSource({
        "en-US, AUTOMATIC", "en-GB, AUTOMATIC", "es-ES, AUTOMATIC", "de-DE, AUTOMATIC",
        "ja-JP, AUTOMATIC", "ar-EG, AUTOMATIC", "und, AUTOMATIC",
        "en-US, H24", "de-DE, H12", "ja-JP, H12", "ar-EG, H24", "und, H12"})
    void everyFormatResolvesAcrossLocales(String tag, HourCycle cycle) {
        var formats = new TimeFormats(Locale.forLanguageTag(tag), cycle);
        var zone = ZoneId.of("UTC");

        assertFalse(formats.hour(T).isBlank());
        assertFalse(formats.time(T).isBlank());
        assertFalse(formats.since(T.atZone(zone), T.atZone(zone)).isBlank());
        assertFalse(formats.since(T.minusDays(2).atZone(zone), T.atZone(zone)).isBlank());
        assertFalse(formats.dayName(T.toLocalDate().plusDays(1), T.toLocalDate()).isBlank());
    }

    @Test
    void followsLocaleHourCycle() {
        assertEquals("2\u202FPM", new TimeFormats(Locale.US).hour(T));
        assertEquals("2:05\u202FPM", new TimeFormats(Locale.US).time(T));
        assertEquals("14:05", new TimeFormats(Locale.UK).time(T));
    }

    @Test
    void forcedHourCycleOverridesLocale() {
        assertEquals("14:05", new TimeFormats(Locale.US, HourCycle.H24).time(T));
        assertEquals("14", new TimeFormats(Locale.US, HourCycle.H24).hour(T));
        assertEquals("2:05\u202Fpm", new TimeFormats(Locale.UK, HourCycle.H12).time(T), "en-GB writes pm in lower case");
    }

    @Test
    void sinceIncludesDateOnlyForEarlierDays() {
        var f = new TimeFormats(Locale.US);
        var zone = ZoneId.of("UTC");
        assertEquals("2:05\u202FPM", f.since(T.atZone(zone), T.plusHours(1).atZone(zone)));
        assertEquals("Dec 18, 2:05\u202FPM", f.since(T.atZone(zone), T.plusDays(1).atZone(zone)));
    }

    @Test
    void dayNamesAndDuration() {
        var f = new TimeFormats(Locale.US);
        var today = LocalDate.of(2026, 12, 18);
        assertEquals("Today", f.dayName(today, today));
        assertEquals("Sat", f.dayName(today.plusDays(1), today));
        assertEquals("9h 18m", TimeFormats.duration(Duration.ofMinutes(9 * 60 + 18)));
    }
}
