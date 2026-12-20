package dev.brisa.domain;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

/// Formats metric domain values for display in a [UnitSystem] and [Locale].
/// Missing values (`NaN`) are rendered as an em dash.
public final class UnitFormatter {

    public static final String MISSING = "—";

    private final UnitSystem units;
    private final Locale locale;

    public UnitFormatter(UnitSystem units, Locale locale) {
        this.units = Objects.requireNonNull(units);
        this.locale = Objects.requireNonNull(locale);
    }

    public UnitSystem units() {
        return units;
    }

    /// Rounded temperature with a bare degree sign, e.g. "21°".
    public String temperature(double celsius) {
        if (Double.isNaN(celsius)) {
            return MISSING;
        }
        return whole(units.temperature(celsius)) + "°";
    }

    /// e.g. "15 km/h" or "9 mph".
    public String speed(double kmh) {
        if (Double.isNaN(kmh)) {
            return MISSING;
        }
        return whole(units.speed(kmh)) + " " + units.speedUnit();
    }

    /// e.g. "1.2 mm" or "0.05 in".
    public String precipitation(double mm) {
        if (Double.isNaN(mm)) {
            return MISSING;
        }
        int digits = units == UnitSystem.METRIC ? 1 : 2;
        return decimal(units.precipitation(mm), digits) + " " + units.precipitationUnit();
    }

    /// e.g. "1014 hPa" or "29.94 inHg".
    public String pressure(double hPa) {
        if (Double.isNaN(hPa)) {
            return MISSING;
        }
        double value = units.pressure(hPa);
        String number = units == UnitSystem.METRIC ? whole(value) : decimal(value, 2);
        return number + " " + units.pressureUnit();
    }

    /// e.g. "8.5 km" below ten units, "22 km" above.
    public String distance(double meters) {
        if (Double.isNaN(meters)) {
            return MISSING;
        }
        double value = units.distance(meters);
        String number = value < 10 ? decimal(value, 1) : whole(value);
        return number + " " + units.distanceUnit();
    }

    /// e.g. "88%".
    public String percent(double percent) {
        if (Double.isNaN(percent)) {
            return MISSING;
        }
        return whole(percent) + "%";
    }

    /// A rounded whole number in the locale's digits, e.g. "7" for a UV index.
    /// Callers check for `NaN` first.
    public String whole(double value) {
        return NumberFormat.getIntegerInstance(locale).format(Math.round(value));
    }

    private String decimal(double value, int digits) {
        var format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(digits);
        format.setMaximumFractionDigits(digits);
        return format.format(value);
    }
}
