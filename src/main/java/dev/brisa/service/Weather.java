package dev.brisa.service;

import dev.brisa.domain.AirQuality;
import dev.brisa.domain.Forecast;

import java.time.Instant;
import java.util.Optional;

/// Everything the UI needs for one location.
///
/// @param updatedAt when the forecast was fetched from the network
/// @param stale     true if the network failed and an expired cached forecast is shown
public record Weather(
    Forecast forecast,
    Optional<AirQuality> airQuality,
    Instant updatedAt,
    boolean stale
) {}
