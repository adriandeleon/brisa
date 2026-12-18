package dev.brisa.app;

import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Theme;

import java.util.function.Supplier;

/// An AtlantaFX theme family with a light and a dark variant.
public enum ThemeFamily {

    CUPERTINO("Cupertino", CupertinoLight::new, CupertinoDark::new),
    PRIMER("Primer", PrimerLight::new, PrimerDark::new),
    NORD("Nord", NordLight::new, NordDark::new);

    private final String displayName;
    private final Supplier<Theme> light;
    private final Supplier<Theme> dark;

    ThemeFamily(String displayName, Supplier<Theme> light, Supplier<Theme> dark) {
        this.displayName = displayName;
        this.light = light;
        this.dark = dark;
    }

    public String displayName() {
        return displayName;
    }

    public Theme variant(boolean darkMode) {
        return darkMode ? dark.get() : light.get();
    }
}
