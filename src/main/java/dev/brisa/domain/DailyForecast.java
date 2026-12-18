package dev.brisa.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/// One day of forecast. Metric units; missing values are `NaN`.
/// Sunrise/sunset are empty during polar day or night.
public record DailyForecast(
    LocalDate date,
    WeatherCode code,
    double temperatureMax,
    double temperatureMin,
    Optional<LocalDateTime> sunrise,
    Optional<LocalDateTime> sunset,
    double uvIndexMax,
    double precipitationSum,
    double precipitationProbabilityMax,
    double windSpeedMax,
    double windGustsMax,
    double windDirectionDominant
) {}
