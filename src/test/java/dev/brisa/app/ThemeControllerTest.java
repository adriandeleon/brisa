package dev.brisa.app;

import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.ColorScheme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeControllerTest {

    @Test
    void systemAppearanceFollowsColorScheme() {
        assertInstanceOf(CupertinoLight.class,
            ThemeController.resolve(ThemeFamily.CUPERTINO, Appearance.SYSTEM, ColorScheme.LIGHT));
        assertInstanceOf(CupertinoDark.class,
            ThemeController.resolve(ThemeFamily.CUPERTINO, Appearance.SYSTEM, ColorScheme.DARK));
    }

    @ParameterizedTest
    @EnumSource(ColorScheme.class)
    void explicitAppearanceIgnoresColorScheme(ColorScheme scheme) {
        assertInstanceOf(PrimerLight.class,
            ThemeController.resolve(ThemeFamily.PRIMER, Appearance.LIGHT, scheme));
        assertInstanceOf(NordDark.class,
            ThemeController.resolve(ThemeFamily.NORD, Appearance.DARK, scheme));
    }

    @ParameterizedTest
    @EnumSource(ThemeFamily.class)
    void everyFamilyHasMatchingDarkFlag(ThemeFamily family) {
        assertFalse(family.variant(false).isDarkMode());
        assertTrue(family.variant(true).isDarkMode());
    }
}
