package dev.brisa.domain;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

/// Formats metric domain values for display in a [UnitSystem] and [Locale].
/// Temperatures use their own primary [TemperatureUnit], optionally with a secondary one
/// shown beside it. Missing values (`NaN`) are rendered as an em dash.
public final class UnitFormatter {

    public static final String MISSING = "—";

    private final UnitSystem units;
    private final TemperatureUnit primaryTemperature;
    private final TemperatureUnit secondaryTemperature;
    private final Locale locale;

    /// Temperatures in the unit system's own scale only.
    public UnitFormatter(UnitSystem units, Locale locale) {
        this(units, units.defaultTemperatureUnit(), null, locale);
    }

    /// @param secondaryTemperature shown smaller beside the primary one, or `null` for none
    public UnitFormatter(UnitSystem units, TemperatureUnit primaryTemperature, TemperatureUnit secondaryTemperature,
                         Locale locale) {
        this.units = Objects.requireNonNull(units);
        this.primaryTemperature = Objects.requireNonNull(primaryTemperature);
        if (secondaryTemperature == primaryTemperature) {
            throw new IllegalArgumentException("secondary temperature unit must differ from the primary one");
        }
        this.secondaryTemperature = secondaryTemperature;
        this.locale = Objects.requireNonNull(locale);
    }

    /// Temperatures as `mode` shows them, `preferred` first when it shows both.
    public static UnitFormatter of(UnitSystem units, TemperatureMode mode, TemperatureUnit preferred, Locale locale) {
        return new UnitFormatter(units, mode.primary(preferred), mode.secondary(preferred), locale);
    }

    public UnitSystem units() {
        return units;
    }

    public TemperatureUnit temperatureUnit() {
        return primaryTemperature;
    }

    /// Whether temperatures come with a second scale.
    public boolean hasSecondaryTemperature() {
        return secondaryTemperature != null;
    }

    /// A temperature converted to the primary scale, unrounded (for charts).
    public double temperatureValue(double celsius) {
        return primaryTemperature.fromCelsius(celsius);
    }

    /// Rounded temperature in the primary scale with a bare degree sign, e.g. "21°".
    public String temperature(double celsius) {
        if (Double.isNaN(celsius)) {
            return MISSING;
        }
        return whole(primaryTemperature.fromCelsius(celsius)) + "°";
    }

    /// Rounded temperature in the secondary scale with its symbol, e.g. "70°F"; empty when
    /// there is no secondary scale or the value is missing.
    public String secondaryTemperature(double celsius) {
        if (secondaryTemperature == null || Double.isNaN(celsius)) {
            return "";
        }
        return whole(secondaryTemperature.fromCelsius(celsius)) + secondaryTemperature.symbol();
    }

    /// Both scales in one string for plain text (tooltips, the tray, screen readers),
    /// e.g. "21° (70°F)", or just "21°" with a single scale.
    public String temperatures(double celsius) {
        String secondary = secondaryTemperature(celsius);
        return secondary.isEmpty() ? temperature(celsius) : temperature(celsius) + " (" + secondary + ")";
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
