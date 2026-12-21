package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.forecast.DetailTile;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/// User preferences.
///
/// @param integratedTitleBar draw the window controls inside the app's header bar
///                           instead of using the system title bar
/// @param trayIcon           show the current weather as a system tray icon
/// @param closeToTray        closing the window hides it to the tray (when the icon is shown)
/// @param hiddenTiles        detail tiles switched off; stored as the hidden ones so that tiles
///                           added in later versions show by default
/// @param showDayDetail      show the selected day's hourly charts below the tiles
public record Settings(
    UnitSystem units,
    ThemeFamily theme,
    Appearance appearance,
    HourCycle hourCycle,
    boolean reduceMotion,
    boolean integratedTitleBar,
    boolean trayIcon,
    boolean closeToTray,
    Set<DetailTile> hiddenTiles,
    boolean showDayDetail
) {

    public Settings {
        Objects.requireNonNull(units);
        Objects.requireNonNull(theme);
        Objects.requireNonNull(appearance);
        Objects.requireNonNull(hourCycle);
        hiddenTiles = Set.copyOf(hiddenTiles);
    }

    public static Settings defaults(Locale locale) {
        return new Settings(UnitSystem.forLocale(locale), ThemeFamily.CUPERTINO, Appearance.SYSTEM,
            HourCycle.AUTOMATIC, false, true, false, true, Set.of(), true);
    }
}
