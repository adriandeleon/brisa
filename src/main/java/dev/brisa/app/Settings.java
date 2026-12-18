package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;

import java.util.Locale;
import java.util.Objects;

/// User preferences.
///
/// @param integratedTitleBar draw the window controls inside the app's header bar
///                           instead of using the system title bar
/// @param trayIcon           show the current weather as a system tray icon
/// @param closeToTray        closing the window hides it to the tray (when the icon is shown)
public record Settings(
    UnitSystem units,
    ThemeFamily theme,
    Appearance appearance,
    HourCycle hourCycle,
    boolean reduceMotion,
    boolean integratedTitleBar,
    boolean trayIcon,
    boolean closeToTray
) {

    public Settings {
        Objects.requireNonNull(units);
        Objects.requireNonNull(theme);
        Objects.requireNonNull(appearance);
        Objects.requireNonNull(hourCycle);
    }

    public static Settings defaults(Locale locale) {
        return new Settings(UnitSystem.forLocale(locale), ThemeFamily.CUPERTINO, Appearance.SYSTEM,
            HourCycle.AUTOMATIC, false, true, false, true);
    }
}
