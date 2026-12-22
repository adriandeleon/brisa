package dev.brisa.domain;

import dev.brisa.util.Messages;

import java.util.Locale;

/// A temperature scale. Domain values are always Celsius; this converts for display.
public enum TemperatureUnit {

    CELSIUS("°C"),
    FAHRENHEIT("°F");

    private final String symbol;

    TemperatureUnit(String symbol) {
        this.symbol = symbol;
    }

    public double fromCelsius(double celsius) {
        return this == CELSIUS ? celsius : celsius * 9.0 / 5.0 + 32.0;
    }

    /// The other scale, shown second when both are.
    public TemperatureUnit other() {
        return this == CELSIUS ? FAHRENHEIT : CELSIUS;
    }

    public String displayName() {
        return Messages.get("temperatureUnit." + name().toLowerCase(Locale.ROOT));
    }

    /// e.g. "°C".
    public String symbol() { return symbol; }
}
