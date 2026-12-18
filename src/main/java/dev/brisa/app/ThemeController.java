package dev.brisa.app;

import atlantafx.base.theme.Theme;
import atlantafx.base.theme.ThemeManager;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;

/// Applies the selected AtlantaFX theme and keeps it in sync with the OS color scheme.
///
/// AtlantaFX's `ThemeManager` only reads the platform color scheme once at startup,
/// so this controller listens to `Platform.getPreferences().colorSchemeProperty()`
/// and re-applies the theme whenever the OS switches between light and dark.
///
/// Must be created and used on the JavaFX Application Thread.
public final class ThemeController {

    private final ObjectProperty<ThemeFamily> family = new SimpleObjectProperty<>(ThemeFamily.CUPERTINO);
    private final ObjectProperty<Appearance> appearance = new SimpleObjectProperty<>(Appearance.SYSTEM);
    private final ReadOnlyBooleanWrapper dark = new ReadOnlyBooleanWrapper();

    public ThemeController() {
        var systemScheme = Platform.getPreferences().colorSchemeProperty();
        systemScheme.addListener((_, _, _) -> apply());
        family.addListener((_, _, _) -> apply());
        appearance.addListener((_, _, _) -> apply());
        apply();
    }

    /// Pure resolution of the effective theme; separated for testing.
    static boolean isDark(Appearance appearance, ColorScheme systemScheme) {
        return switch (appearance) {
            case LIGHT -> false;
            case DARK -> true;
            case SYSTEM -> systemScheme == ColorScheme.DARK;
        };
    }

    static Theme resolve(ThemeFamily family, Appearance appearance, ColorScheme systemScheme) {
        return family.variant(isDark(appearance, systemScheme));
    }

    private void apply() {
        var theme = resolve(family.get(), appearance.get(), Platform.getPreferences().getColorScheme());
        dark.set(theme.isDarkMode());
        ThemeManager.instance().setTheme(theme);
    }

    public ObjectProperty<ThemeFamily> familyProperty() {
        return family;
    }

    public ObjectProperty<Appearance> appearanceProperty() {
        return appearance;
    }

    /// True when the effective theme is dark; views use it to adjust custom graphics.
    public ReadOnlyBooleanProperty darkProperty() {
        return dark.getReadOnlyProperty();
    }
}
