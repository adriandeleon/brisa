package dev.brisa.domain;

import java.time.ZoneId;
import java.util.Objects;

/// A place the user can get weather for.
///
/// @param id          Open-Meteo/GeoNames id, or 0 for ad-hoc coordinates
/// @param name        place name, e.g. "Madrid"
/// @param region      first-level admin area (state/province), may be empty
/// @param country     country name, may be empty
/// @param countryCode ISO-3166 alpha-2 code, may be empty
/// @param zone        the place's time zone
public record Location(
    long id,
    String name,
    String region,
    String country,
    String countryCode,
    double latitude,
    double longitude,
    ZoneId zone
) {

    public Location {
        Objects.requireNonNull(name, "name");
        region = Objects.requireNonNullElse(region, "");
        country = Objects.requireNonNullElse(country, "");
        countryCode = Objects.requireNonNullElse(countryCode, "");
        Objects.requireNonNull(zone, "zone");
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("latitude out of range: " + latitude);
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("longitude out of range: " + longitude);
        }
    }

    /// Secondary line for lists and search results, e.g. "Iowa, United States".
    public String subtitle() {
        if (region.isEmpty() || region.equals(name)) {
            return country;
        }
        return country.isEmpty() ? region : region + ", " + country;
    }
}
