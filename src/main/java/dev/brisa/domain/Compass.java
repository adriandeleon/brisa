package dev.brisa.domain;

import dev.brisa.util.Messages;
import java.util.Locale;

/// Converts bearings in degrees to compass points.
public final class Compass {

    private static final String[] POINTS_8 = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Compass() {}

    /// 8-point compass label for a meteorological bearing (direction the wind comes from),
    /// or an empty string if `degrees` is `NaN`.
    public static String point(double degrees) {
        if (Double.isNaN(degrees)) {
            return "";
        }
        double normalized = ((degrees % 360) + 360) % 360;
        int index = (int) Math.round(normalized / 45.0) % POINTS_8.length;
        return Messages.get("compass." + POINTS_8[index].toLowerCase(Locale.ROOT));
    }
}
