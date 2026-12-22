package dev.brisa.app;

import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowStateTest {

    private static final List<Rectangle2D> ONE_SCREEN = List.of(new Rectangle2D(0, 0, 1920, 1080));

    @TempDir
    Path dir;

    @Test
    void roundTrips() throws Exception {
        var store = new WindowStateStore(dir.resolve("cfg/window.json"));
        var state = new WindowState(100, 50, 1200, 800, true);
        store.save(state);
        assertEquals(Optional.of(state), store.load());
    }

    @Test
    void missingOrBrokenFileGivesNothing() throws Exception {
        var file = dir.resolve("window.json");
        var store = new WindowStateStore(file);
        assertEquals(Optional.empty(), store.load());

        Files.writeString(file, "{not json");
        assertEquals(Optional.empty(), store.load());

        Files.writeString(file, "{\"x\": 0, \"y\": 0, \"width\": -5, \"height\": 600}");
        assertEquals(Optional.empty(), store.load());

        Files.writeString(file, "{\"x\": 0, \"y\": 0}");
        assertEquals(Optional.empty(), store.load());
    }

    @Test
    void rejectsImpossibleBounds() {
        assertThrows(IllegalArgumentException.class, () -> new WindowState(0, 0, 0, 600, false));
        assertThrows(IllegalArgumentException.class, () -> new WindowState(Double.NaN, 0, 800, 600, false));
    }

    @Test
    void reachableOnlyWithTheTitleBarOnAScreen() {
        assertTrue(new WindowState(100, 100, 1120, 760, false).reachableOn(ONE_SCREEN));
        // Mostly off the right edge, but enough of the title bar is left to grab.
        assertTrue(new WindowState(1700, 100, 1120, 760, false).reachableOn(ONE_SCREEN));
        // On a monitor that is gone.
        assertFalse(new WindowState(2500, 100, 1120, 760, false).reachableOn(ONE_SCREEN));
        // Title bar above the top of the screen.
        assertFalse(new WindowState(100, -500, 1120, 760, false).reachableOn(ONE_SCREEN));
        // On the second of two screens.
        var two = List.of(ONE_SCREEN.getFirst(), new Rectangle2D(1920, 0, 2560, 1440));
        assertTrue(new WindowState(2500, 100, 1120, 760, false).reachableOn(two));
    }
}
