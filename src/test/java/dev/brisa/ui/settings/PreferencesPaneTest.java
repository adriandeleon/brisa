package dev.brisa.ui.settings;

import atlantafx.base.controls.ToggleSwitch;
import dev.brisa.app.AppSettings;
import dev.brisa.app.Settings;
import dev.brisa.app.SettingsStore;
import dev.brisa.ui.Fx;
import dev.brisa.util.Messages;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Scene;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Locale;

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
}
