package dev.brisa.ui;

import dev.brisa.util.Messages;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/// Locale-aware date/time formatting. With [HourCycle#AUTOMATIC], hours follow the
/// locale's 12/24-hour convention (the `j` skeleton); otherwise `h` or `H` is forced
/// while keeping the locale's separators and AM/PM wording.
public final class TimeFormats {

    private final Locale locale;
    private final DateTimeFormatter hour;
    private final DateTimeFormatter time;
    private final DateTimeFormatter dateTime;

    public TimeFormats(Locale locale) {
        this(locale, HourCycle.AUTOMATIC);
    }

    public TimeFormats(Locale locale, HourCycle cycle) {
        this.locale = locale;
        String h = switch (cycle) {
            case AUTOMATIC -> "j";
            case H12 -> "h";
            case H24 -> "H";
        };
        this.hour = DateTimeFormatter.ofLocalizedPattern(h).withLocale(locale);
        this.time = DateTimeFormatter.ofLocalizedPattern(h + "m").withLocale(locale);
        this.dateTime = DateTimeFormatter.ofLocalizedPattern("MMMd" + h + "m").withLocale(locale);
    }

    public static TimeFormats system() {
        return system(HourCycle.AUTOMATIC);
    }

    public static TimeFormats system(HourCycle cycle) {
        return new TimeFormats(Locale.getDefault(Locale.Category.FORMAT), cycle);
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
            return Messages.get("time.today");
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
        var number = NumberFormat.getIntegerInstance(Locale.getDefault(Locale.Category.FORMAT));
        return Messages.format("time.duration", number.format(d.toHours()), number.format(d.toMinutesPart()));
    }
}
