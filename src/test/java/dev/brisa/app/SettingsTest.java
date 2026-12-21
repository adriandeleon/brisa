package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.forecast.DetailTile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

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
        settings.hourCycleProperty().set(HourCycle.H24);
        settings.reduceMotionProperty().set(true);
        settings.integratedTitleBarProperty().set(false);
        settings.trayIconProperty().set(true);
        settings.hiddenTilesProperty().set(Set.of(DetailTile.PRESSURE, DetailTile.UV));
        settings.showDayDetailProperty().set(false);

        var reloaded = new AppSettings(store).snapshot();
        assertEquals(new Settings(UnitSystem.IMPERIAL, ThemeFamily.CUPERTINO, Appearance.SYSTEM, HourCycle.H24, true,
            false, true, true, Set.of(DetailTile.UV, DetailTile.PRESSURE), false), reloaded);
    }

    @Test
    void detailSettingsDefaultToEverythingShown() {
        assertEquals(Set.of(), DEFAULTS.hiddenTiles());
        assertTrue(DEFAULTS.showDayDetail());
    }

    @Test
    void hiddenTilesFromANewerVersionAreSkipped() throws Exception {
        var file = dir.resolve("settings.json");
        Files.writeString(file, """
            {"hiddenTiles": ["WIND", "POLLEN", 3], "showDayDetail": false}
            """);

        var loaded = new SettingsStore(file, DEFAULTS).load();

        assertEquals(Set.of(DetailTile.WIND), loaded.hiddenTiles());
        assertFalse(loaded.showDayDetail());
    }

    @Test
    void savedHiddenTilesFollowTheTileOrder() throws Exception {
        var file = dir.resolve("settings.json");
        var settings = new AppSettings(new SettingsStore(file, DEFAULTS));
        settings.hiddenTilesProperty().set(Set.of(DetailTile.AIR_QUALITY, DetailTile.FEELS_LIKE, DetailTile.SUN));
        String json = Files.readString(file).replaceAll("\\s", "");
        assertTrue(json.contains("\"hiddenTiles\":[\"FEELS_LIKE\",\"SUN\",\"AIR_QUALITY\"]"), json);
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
    }

    @Test
    void garbageFileGivesDefaults() throws Exception {
        var file = dir.resolve("settings.json");
        Files.writeString(file, "not json at all");
        assertEquals(DEFAULTS, new SettingsStore(file, DEFAULTS).load());
    }
}
