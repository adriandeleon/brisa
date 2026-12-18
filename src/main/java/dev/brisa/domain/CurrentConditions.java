package dev.brisa.domain;

import java.time.LocalDateTime;

/// Conditions right now. All quantities are metric (°C, km/h, mm, hPa, m, %);
/// convert for display with [UnitFormatter]. Missing values are `NaN`.
///
/// @param time local time at the location
public record CurrentConditions(
    LocalDateTime time,
    WeatherCode code,
    boolean isDay,
    double temperature,
    double apparentTemperature,
    double dewPoint,
    double humidity,
    double precipitation,
    double cloudCover,
    double pressure,
    double windSpeed,
    double windDirection,
    double windGusts,
    double uvIndex,
    double visibility
) {}
