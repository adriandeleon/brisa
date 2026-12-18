package dev.brisa.ui;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/// Locale-aware date/time formatting. Hours follow the locale's 12/24-hour
/// convention via the `j` skeleton.
public final class TimeFormats {

    private final Locale locale;
    private final DateTimeFormatter hour;
    private final DateTimeFormatter time;
    private final DateTimeFormatter dateTime;

    public TimeFormats(Locale locale) {
        this.locale = locale;
        this.hour = DateTimeFormatter.ofLocalizedPattern("j").withLocale(locale);
        this.time = DateTimeFormatter.ofLocalizedPattern("jm").withLocale(locale);
        this.dateTime = DateTimeFormatter.ofLocalizedPattern("MMMdjm").withLocale(locale);
    }

    public static TimeFormats system() {
        return new TimeFormats(Locale.getDefault(Locale.Category.FORMAT));
    }

    /// e.g. "14" or "2 PM".
    public String hour(LocalDateTime t) {
        return hour.format(t);
    }

    /// e.g. "14:05" or "2:05 PM".
    public String time(LocalDateTime t) {
        return time.format(t);
    }

    /// "Today" for `today`, otherwise the short weekday, e.g. "Mon".
    public String dayName(LocalDate date, LocalDate today) {
        if (date.equals(today)) {
            return "Today";
        }
        return date.getDayOfWeek().getDisplayName(TextStyle.SHORT, locale);
    }

    /// Time of a past instant in the user's zone; includes the date if it isn't today.
    public String since(ZonedDateTime then, ZonedDateTime now) {
        var local = then.withZoneSameInstant(now.getZone()).toLocalDateTime();
        return local.toLocalDate().equals(now.toLocalDate()) ? time(local) : dateTime.format(local);
    }

    public ZoneId userZone() {
        return ZoneId.systemDefault();
    }

    /// e.g. "9h 18m".
    public static String duration(Duration d) {
        return d.toHours() + "h " + d.toMinutesPart() + "m";
    }
}
