package dev.brisa.app;

import dev.brisa.domain.TemperatureMode;
import dev.brisa.domain.TemperatureUnit;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    private static final Settings DEFAULTS = Settings.defaults(Locale.UK);

    @TempDir
    Path dir;

    @Test
    void defaultsFollowLocale() {
        assertEquals(UnitSystem.IMPERIAL, Settings.defaults(Locale.US).units());
        assertEquals(UnitSystem.METRIC, DEFAULTS.units());
        assertEquals(TemperatureMode.FAHRENHEIT, Settings.defaults(Locale.US).temperature());
        assertEquals(TemperatureMode.CELSIUS, DEFAULTS.temperature());
        assertEquals(TemperatureUnit.CELSIUS, DEFAULTS.primaryTemperature());
        assertEquals(ThemeFamily.CUPERTINO, DEFAULTS.theme());
    }

    @Test
    void missingFileGivesDefaults() {
        assertEquals(DEFAULTS, new SettingsStore(dir.resolve("settings.json"), DEFAULTS).load());
    }

    @Test
    void appSettingsSaveEveryChange() {
        var store = new SettingsStore(dir.resolve("cfg/settings.json"), DEFAULTS);
        var settings = new AppSettings(store);

        settings.unitsProperty().set(UnitSystem.IMPERIAL);
        settings.temperatureProperty().set(TemperatureMode.BOTH);
        settings.primaryTemperatureProperty().set(TemperatureUnit.FAHRENHEIT);
        settings.hourCycleProperty().set(HourCycle.H24);
        settings.reduceMotionProperty().set(true);
        settings.integratedTitleBarProperty().set(false);
        settings.trayIconProperty().set(true);
        settings.dayDetailProperty().set(false);
        settings.detailTilesProperty().set(false);

        var reloaded = new AppSettings(store).snapshot();
        assertEquals(new Settings(UnitSystem.IMPERIAL, TemperatureMode.BOTH, TemperatureUnit.FAHRENHEIT,
            ThemeFamily.CUPERTINO, Appearance.SYSTEM, HourCycle.H24, true,
            false, true, true, false, false), reloaded);
    }

    @Test
    void choosingOneScaleMakesItPrimary() {
        var settings = new AppSettings(new SettingsStore(dir.resolve("settings.json"), DEFAULTS));

        settings.temperatureProperty().set(TemperatureMode.FAHRENHEIT);
        assertEquals(TemperatureUnit.FAHRENHEIT, settings.primaryTemperatureProperty().get());

        settings.temperatureProperty().set(TemperatureMode.BOTH);
        assertEquals(TemperatureUnit.FAHRENHEIT, settings.primaryTemperatureProperty().get(),
            "both starts with the scale chosen last as primary");
        settings.primaryTemperatureProperty().set(TemperatureUnit.CELSIUS);
        assertEquals(TemperatureMode.BOTH, settings.temperatureProperty().get());
    }

    @Test
    void olderFilesKeepTheTemperatureTheirUnitsImplied() throws Exception {
        var file = dir.resolve("settings.json");
        Files.writeString(file, """
            {"units": "IMPERIAL", "theme": "NORD"}
            """);

        var loaded = new SettingsStore(file, DEFAULTS).load();

        assertEquals(UnitSystem.IMPERIAL, loaded.units());
        assertEquals(TemperatureMode.FAHRENHEIT, loaded.temperature());
        assertEquals(TemperatureUnit.FAHRENHEIT, loaded.primaryTemperature());
    }

    @Test
    void unknownValuesFallBackIndividually() throws Exception {
        var file = dir.resolve("settings.json");
        Files.writeString(file, """
            {"units": "NAUTICAL", "theme": "NORD", "hourCycle": 12, "reduceMotion": true, "future": 1}
            """);

        var loaded = new SettingsStore(file, DEFAULTS).load();

        assertEquals(UnitSystem.METRIC, loaded.units());
        assertEquals(ThemeFamily.NORD, loaded.theme());
        assertEquals(HourCycle.AUTOMATIC, loaded.hourCycle());
        assertTrue(loaded.reduceMotion());
        assertTrue(loaded.integratedTitleBar(), "missing field keeps the default");
        assertFalse(loaded.trayIcon());
        assertTrue(loaded.closeToTray());
        assertTrue(loaded.dayDetail(), "both forecast sections are shown by default");
        assertTrue(loaded.detailTiles());
    }

    @Test
    void garbageFileGivesDefaults() throws Exception {
        var file = dir.resolve("settings.json");
        Files.writeString(file, "not json at all");
        assertEquals(DEFAULTS, new SettingsStore(file, DEFAULTS).load());
    }
}
