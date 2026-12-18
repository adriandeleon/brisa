package dev.brisa.domain;

import java.time.LocalDateTime;

/// One hour of forecast. Metric units; missing values are `NaN`.
///
/// @param time local time at the location (start of the hour)
public record HourlyForecast(
    LocalDateTime time,
    WeatherCode code,
    boolean isDay,
    double temperature,
    double apparentTemperature,
    double humidity,
    double precipitationProbability,
    double precipitation,
    double windSpeed,
    double windDirection,
    double uvIndex
) {}
