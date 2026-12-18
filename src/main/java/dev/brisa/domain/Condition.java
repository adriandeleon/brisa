package dev.brisa.domain;

/// Coarse weather category used to pick icons and hero backgrounds.
public enum Condition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN;

    public boolean isPrecipitation() {
        return switch (this) {
            case DRIZZLE, RAIN, FREEZING_RAIN, SNOW, THUNDERSTORM -> true;
            default -> false;
        };
    }
}
