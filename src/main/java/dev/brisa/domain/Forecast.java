package dev.brisa.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/// Complete forecast for one location. Times are local to [#zone()].
public record Forecast(
    Location location,
    ZoneId zone,
    CurrentConditions current,
    List<HourlyForecast> hourly,
    List<DailyForecast> daily
) {

    public Forecast {
        hourly = List.copyOf(hourly);
        daily = List.copyOf(daily);
    }

    /// Up to `count` hours starting with the hour that contains `from`.
    public List<HourlyForecast> hourlyFrom(LocalDateTime from, int count) {
        var start = from.truncatedTo(ChronoUnit.HOURS);
        return hourly.stream()
            .filter(h -> !h.time().isBefore(start))
            .limit(count)
            .toList();
    }

    /// The 24 (or fewer) hourly entries of one calendar day.
    public List<HourlyForecast> hourlyOn(LocalDate date) {
        return hourly.stream()
            .filter(h -> h.time().toLocalDate().equals(date))
            .toList();
    }

    /// The daily entry for the location's current date, if present.
    public Optional<DailyForecast> today() {
        return day(current.time().toLocalDate());
    }

    /// The daily entry for `date`, if present.
    public Optional<DailyForecast> day(LocalDate date) {
        return daily.stream().filter(d -> d.date().equals(date)).findFirst();
    }
}
