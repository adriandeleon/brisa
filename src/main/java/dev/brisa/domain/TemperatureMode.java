package dev.brisa.domain;

import dev.brisa.util.Messages;

import java.util.Locale;

/// Which temperatures are shown: one scale, or both, with a primary one shown large and
/// the other smaller beside it.
public enum TemperatureMode {

    CELSIUS,
    FAHRENHEIT,
    BOTH;

    /// The mode showing only `unit`.
    public static TemperatureMode only(TemperatureUnit unit) {
        return unit == TemperatureUnit.CELSIUS ? CELSIUS : FAHRENHEIT;
    }

    /// The unit shown large: the mode's own unit, or `preferred` when both are shown.
    public TemperatureUnit primary(TemperatureUnit preferred) {
        return switch (this) {
            case CELSIUS -> TemperatureUnit.CELSIUS;
            case FAHRENHEIT -> TemperatureUnit.FAHRENHEIT;
            case BOTH -> preferred;
        };
    }

    /// The unit shown smaller beside the primary one, or `null` when only one is shown.
    public TemperatureUnit secondary(TemperatureUnit preferred) {
        return this == BOTH ? preferred.other() : null;
    }

    public String displayName() {
        return Messages.get("temperatureMode." + name().toLowerCase(Locale.ROOT));
    }
}
