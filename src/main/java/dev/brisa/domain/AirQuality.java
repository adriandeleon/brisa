package dev.brisa.domain;

import java.time.LocalDateTime;
import java.util.List;

/// Current air quality plus an hourly AQI series. Pollutants in μg/m³; missing values are `NaN`.
public record AirQuality(
    LocalDateTime time,
    double usAqi,
    double europeanAqi,
    double pm25,
    double pm10,
    double ozone,
    double nitrogenDioxide,
    List<Reading> hourly
) {

    public AirQuality {
        hourly = List.copyOf(hourly);
    }

    public AqiCategory category() {
        return AqiCategory.ofUsAqi(usAqi);
    }

    public record Reading(LocalDateTime time, double usAqi, double europeanAqi) {}
}
