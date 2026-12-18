package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;

import java.util.Locale;
import java.util.Objects;

/// User preferences.
public record Settings(
    UnitSystem units,
    ThemeFamily theme,
    Appearance appearance,
    HourCycle hourCycle,
    boolean reduceMotion
) {

    public Settings {
        Objects.requireNonNull(units);
        Objects.requireNonNull(theme);
        Objects.requireNonNull(appearance);
        Objects.requireNonNull(hourCycle);
    }

    public static Settings defaults(Locale locale) {
        return new Settings(UnitSystem.forLocale(locale), ThemeFamily.CUPERTINO, Appearance.SYSTEM,
            HourCycle.AUTOMATIC, false);
    }
}
