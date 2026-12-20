package dev.brisa.app;

import dev.brisa.ui.Fx;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The headless platform has one 1000×1000 screen.
class MainWindowTest {

    private Stage stage;

    private MainWindow window() {
        stage = new Stage();
        return new MainWindow(stage, new Scene(new Region()), new SimpleBooleanProperty(false),
            new SimpleBooleanProperty(false));
    }

    @AfterEach
    void close() throws Exception {
        Fx.run(() -> stage.hide());
    }

    @Test
    void opensWhereItWas() throws Exception {
        var state = Fx.call(() -> {
            var window = window();
            window.show(Optional.of(new WindowState(40, 30, 700, 500, false)), 900, 700);
            return window.state();
        });
        assertEquals(new WindowState(40, 30, 700, 500, false), state);
    }

    @Test
    void opensAtTheDefaultSizeWhenTheSavedPlaceIsOffScreen() throws Exception {
        Fx.run(() -> {
            var window = window();
            window.show(Optional.of(new WindowState(3000, 30, 700, 500, false)), 900, 700);
            assertEquals(900, stage.getWidth());
            assertTrue(stage.getX() < 1000, "on the screen");
        });
    }

    @Test
    void maximizingKeepsTheNormalBoundsToRestore() throws Exception {
        Fx.run(() -> {
            var window = window();
            window.show(Optional.empty(), 700, 500);
            stage.setX(20);
            stage.setY(10);
            stage.setMaximized(true);
            assertEquals(new WindowState(20, 10, 700, 500, true), window.state());

            // Back to normal, the window's own bounds count again (wherever the platform put it).
            stage.setMaximized(false);
            stage.setWidth(650);
            assertEquals(new WindowState(stage.getX(), stage.getY(), 650, 500, false), window.state());
        });
    }

    @Test
    void restoresMaximized() throws Exception {
        Fx.run(() -> {
            var window = window();
            window.show(Optional.of(new WindowState(40, 30, 700, 500, true)), 900, 700);
            assertTrue(stage.isMaximized());
            assertEquals(new WindowState(40, 30, 700, 500, true), window.state());
        });
    }

    @Test
    void reportsChangesSoTheyCanBeSavedBeforeAnAbruptExit() throws Exception {
        Fx.run(() -> {
            var window = window();
            var events = new java.util.ArrayList<Boolean>();
            window.setOnStateChanged(events::add);
            window.show(Optional.empty(), 700, 500);

            events.clear();
            stage.setX(25);
            stage.setWidth(720);
            assertEquals(java.util.List.of(false, false), events, "moves and resizes: save soon");

            events.clear();
            stage.hide();
            assertEquals(java.util.List.of(true), events, "hiding: save now");
        });
    }

    @Test
    void hidingToTheTrayKeepsTheWindowState() throws Exception {
        Fx.run(() -> {
            var window = window();
            window.setHideOnClose(() -> true);
            window.show(Optional.of(new WindowState(40, 30, 700, 500, false)), 900, 700);
            stage.hide();
            assertFalse(stage.isShowing());
            assertEquals(new WindowState(40, 30, 700, 500, false), window.state());
        });
    }
}
