package dev.brisa.domain;

/// A temperature scale. Domain values are always Celsius; this converts for display.
public enum TemperatureUnit {

    CELSIUS("Celsius", "°C"),
    FAHRENHEIT("Fahrenheit", "°F");

    private final String displayName;
    private final String symbol;

    TemperatureUnit(String displayName, String symbol) {
        this.displayName = displayName;
        this.symbol = symbol;
    }

    public double fromCelsius(double celsius) {
        return this == CELSIUS ? celsius : celsius * 9.0 / 5.0 + 32.0;
    }

    /// The other scale, shown second when both are.
    public TemperatureUnit other() {
        return this == CELSIUS ? FAHRENHEIT : CELSIUS;
    }

    public String displayName() { return displayName; }

    /// e.g. "°C".
    public String symbol() { return symbol; }
}
