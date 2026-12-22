package dev.brisa.domain;

import dev.brisa.util.Messages;
import java.util.Locale;

/// US EPA Air Quality Index categories.
public enum AqiCategory {

    GOOD(0, 50),
    MODERATE(51, 100),
    UNHEALTHY_FOR_SENSITIVE_GROUPS(101, 150),
    UNHEALTHY(151, 200),
    VERY_UNHEALTHY(201, 300),
    HAZARDOUS(301, Integer.MAX_VALUE),
    UNKNOWN(-1, -1);

    private final int min;
    private final int max;

    AqiCategory(int min, int max) {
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
        return Messages.get("aqi." + name().toLowerCase(Locale.ROOT));
    }
}
