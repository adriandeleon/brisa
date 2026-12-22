package dev.brisa.app;

import dev.brisa.domain.TemperatureMode;
import dev.brisa.domain.TemperatureUnit;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;

import java.util.Locale;
import java.util.Objects;

/// User preferences.
///
/// @param units              wind, rain, pressure and distance units
/// @param temperature        Celsius, Fahrenheit, or both
/// @param primaryTemperature the unit shown large when both are shown; kept in step with the
///                           single unit otherwise, so switching to both starts from it
/// @param integratedTitleBar draw the window controls inside the app's header bar
///                           instead of using the system title bar
/// @param trayIcon           show the current weather as a system tray icon
/// @param closeToTray        closing the window hides it to the tray (when the icon is shown)
/// @param dayDetail          show the charts for the day picked in the 10-day forecast
/// @param detailTiles        show the detail tiles (feels like, UV, wind, sun, air quality…)
public record Settings(
    UnitSystem units,
    TemperatureMode temperature,
    TemperatureUnit primaryTemperature,
    ThemeFamily theme,
    Appearance appearance,
    HourCycle hourCycle,
    boolean reduceMotion,
    boolean integratedTitleBar,
    boolean trayIcon,
    boolean closeToTray,
    boolean dayDetail,
    boolean detailTiles
) {

    public Settings {
        Objects.requireNonNull(units);
        Objects.requireNonNull(temperature);
        Objects.requireNonNull(primaryTemperature);
        Objects.requireNonNull(theme);
        Objects.requireNonNull(appearance);
        Objects.requireNonNull(hourCycle);
    }

    public static Settings defaults(Locale locale) {
        var units = UnitSystem.forLocale(locale);
        var temperature = units.defaultTemperatureUnit();
        return new Settings(units, TemperatureMode.only(temperature), temperature, ThemeFamily.CUPERTINO, Appearance.SYSTEM,
            HourCycle.AUTOMATIC, false, true, false, true, true, true);
    }
}
