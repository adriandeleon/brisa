package dev.brisa.domain;

import java.util.Locale;
import java.util.Set;

/// Display unit system. Domain values are always metric; this converts for display.
public enum UnitSystem {

    METRIC("°C", "km/h", "mm", "hPa", "km"),
    IMPERIAL("°F", "mph", "in", "inHg", "mi");

    /// Countries that conventionally use Fahrenheit/miles.
    private static final Set<String> IMPERIAL_COUNTRIES = Set.of("US", "LR", "MM");

    private final String temperatureUnit;
    private final String speedUnit;
    private final String precipitationUnit;
    private final String pressureUnit;
    private final String distanceUnit;

    UnitSystem(String temperatureUnit, String speedUnit, String precipitationUnit,
               String pressureUnit, String distanceUnit) {
        this.temperatureUnit = temperatureUnit;
        this.speedUnit = speedUnit;
        this.precipitationUnit = precipitationUnit;
        this.pressureUnit = pressureUnit;
        this.distanceUnit = distanceUnit;
    }

    /// Sensible default for a locale; the user can override it in settings.
    public static UnitSystem forLocale(Locale locale) {
        return IMPERIAL_COUNTRIES.contains(locale.getCountry()) ? IMPERIAL : METRIC;
    }

    /// The temperature scale this system uses, the default when no other is chosen.
    public TemperatureUnit defaultTemperatureUnit() {
        return this == METRIC ? TemperatureUnit.CELSIUS : TemperatureUnit.FAHRENHEIT;
    }

    public double temperature(double celsius) {
        return defaultTemperatureUnit().fromCelsius(celsius);
    }

    public double speed(double kmh) {
        return this == METRIC ? kmh : kmh / 1.609344;
    }

    public double precipitation(double mm) {
        return this == METRIC ? mm : mm / 25.4;
    }

    public double pressure(double hPa) {
        return this == METRIC ? hPa : hPa * 0.0295299830714;
    }

    public double distance(double meters) {
        return this == METRIC ? meters / 1000.0 : meters / 1609.344;
    }

    public String temperatureUnit() { return temperatureUnit; }
    public String speedUnit() { return speedUnit; }
    public String precipitationUnit() { return precipitationUnit; }
    public String pressureUnit() { return pressureUnit; }
    public String distanceUnit() { return distanceUnit; }
}
