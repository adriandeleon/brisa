package dev.brisa.domain;

/// US EPA Air Quality Index categories.
public enum AqiCategory {

    GOOD("Good", 0, 50),
    MODERATE("Moderate", 51, 100),
    UNHEALTHY_FOR_SENSITIVE_GROUPS("Unhealthy for sensitive groups", 101, 150),
    UNHEALTHY("Unhealthy", 151, 200),
    VERY_UNHEALTHY("Very unhealthy", 201, 300),
    HAZARDOUS("Hazardous", 301, Integer.MAX_VALUE),
    UNKNOWN("Unknown", -1, -1);

    private final String label;
    private final int min;
    private final int max;

    AqiCategory(String label, int min, int max) {
        this.label = label;
        this.min = min;
        this.max = max;
    }

    public static AqiCategory ofUsAqi(double aqi) {
        if (Double.isNaN(aqi) || aqi < 0) {
            return UNKNOWN;
        }
        long rounded = Math.round(aqi);
        for (var category : values()) {
            if (category != UNKNOWN && rounded >= category.min && rounded <= category.max) {
                return category;
            }
        }
        return UNKNOWN;
    }

    public String label() {
        return label;
    }
}
