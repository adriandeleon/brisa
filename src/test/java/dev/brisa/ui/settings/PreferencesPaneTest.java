package dev.brisa.ui.settings;

import atlantafx.base.controls.ToggleSwitch;
import dev.brisa.app.AppSettings;
import dev.brisa.app.Settings;
import dev.brisa.app.SettingsStore;
import dev.brisa.ui.Fx;
import dev.brisa.ui.forecast.DetailTile;
import dev.brisa.util.Messages;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferencesPaneTest {

    @TempDir
    Path dir;

    @Test
    void systemReducedMotionShowsTheSwitchOnAndKeepsTheUsersChoice() throws Exception {
        Fx.run(() -> {
            var settings = new AppSettings(new SettingsStore(dir.resolve("settings.json"), Settings.defaults(Locale.UK)));
            var system = new SimpleBooleanProperty(false);
            var pane = new PreferencesPane(settings, new SimpleStringProperty(""), system);
            new Scene(pane).getRoot().applyCss();
            var toggle = (ToggleSwitch) pane.lookupAll(".toggle-switch").stream()
                .filter(n -> Messages.get("prefs.reduceMotion.title").equals(n.getAccessibleText()))
                .findFirst().orElseThrow();

            assertFalse(toggle.isSelected());
            toggle.setSelected(true);
            assertTrue(settings.reduceMotionProperty().get(), "the switch drives the setting");
            toggle.setSelected(false);

            system.set(true);
            assertTrue(toggle.isSelected(), "shown on");
            assertTrue(toggle.isDisabled());
            assertFalse(settings.reduceMotionProperty().get(), "the user's own choice is untouched");
            assertTrue(pane.lookupAll(".label").stream().anyMatch(n ->
                Messages.get("prefs.reduceMotion.system").equals(((javafx.scene.control.Label) n).getText())));

            system.set(false);
            assertFalse(toggle.isSelected(), "back to the user's choice");
            assertFalse(toggle.isDisabled());
            toggle.setSelected(true);
            assertTrue(settings.reduceMotionProperty().get());
        });
    }

    @Test
    void tileCheckboxesAndTheDayDetailSwitchDriveTheSettings() throws Exception {
        Fx.run(() -> {
            var settings = new AppSettings(new SettingsStore(dir.resolve("settings.json"), Settings.defaults(Locale.UK)));
            var pane = new PreferencesPane(settings, new SimpleStringProperty(""), new SimpleBooleanProperty(false));
            new Scene(pane).getRoot().applyCss();
            var boxes = pane.lookupAll(".tile-choices .check-box").stream().map(n -> (CheckBox) n).toList();
            assertEquals(DetailTile.values().length, boxes.size());
            assertTrue(boxes.stream().allMatch(CheckBox::isSelected), "every tile shows by default");

            var uv = boxes.stream().filter(b -> b.getText().equals(DetailTile.UV.label())).findFirst().orElseThrow();
            uv.setSelected(false);
            assertEquals(Set.of(DetailTile.UV), settings.hiddenTilesProperty().get());
            uv.setSelected(true);
            assertEquals(Set.of(), settings.hiddenTilesProperty().get());

            // Changed elsewhere: the boxes follow.
            settings.hiddenTilesProperty().set(Set.of(DetailTile.WIND));
            assertFalse(boxes.get(DetailTile.WIND.ordinal()).isSelected());

            var dayDetail = (ToggleSwitch) pane.lookupAll(".toggle-switch").stream()
                .filter(n -> Messages.get("prefs.dayDetail.title").equals(n.getAccessibleText()))
                .findFirst().orElseThrow();
            assertTrue(dayDetail.isSelected());
            dayDetail.setSelected(false);
            assertFalse(settings.showDayDetailProperty().get());
        });
    }
}
