package dev.brisa.service;

import dev.brisa.domain.Location;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocationStoreTest {

    static final Location MADRID = new Location(3117735, "Madrid", "Madrid", "Spain", "ES",
        40.4165, -3.70256, ZoneId.of("Europe/Madrid"));
    static final Location OSLO = new Location(3143244, "Oslo", "Oslo", "Norway", "NO",
        59.91273, 10.74609, ZoneId.of("Europe/Oslo"));

    @TempDir
    Path dir;

    @Test
    void missingFileIsEmpty() {
        assertEquals(LocationStore.Saved.EMPTY, new LocationStore(dir.resolve("nope.json")).load());
    }

    @Test
    void roundTripsLocationsAndSelection() throws Exception {
        var store = new LocationStore(dir.resolve("config/locations.json"));
        store.save(new LocationStore.Saved(List.of(MADRID, OSLO), 1));

        var loaded = store.load();

        assertEquals(List.of(MADRID, OSLO), loaded.locations());
        assertEquals(1, loaded.selected());
        try (var files = Files.list(dir.resolve("config"))) {
            assertEquals(1, files.count(), "no temp files left behind");
        }
    }

    @Test
    void outOfRangeSelectionIsRepaired() {
        assertEquals(0, new LocationStore.Saved(List.of(MADRID), 5).selected());
        assertEquals(-1, new LocationStore.Saved(List.of(), 0).selected());
    }

    @Test
    void corruptFileIsMovedAsideNotLost() throws Exception {
        var file = dir.resolve("locations.json");
        Files.writeString(file, "{\"locations\": [{\"name\": \"Half-written");

        assertEquals(LocationStore.Saved.EMPTY, new LocationStore(file).load());
        assertTrue(Files.exists(dir.resolve("locations.json.corrupt")));
    }

    @Test
    void invalidEntryIsTreatedAsCorrupt() throws Exception {
        var file = dir.resolve("locations.json");
        Files.writeString(file, "{\"locations\": [{\"name\": \"Nowhere\", \"latitude\": 999, \"longitude\": 0}]}");

        assertEquals(LocationStore.Saved.EMPTY, new LocationStore(file).load());
        assertTrue(Files.exists(dir.resolve("locations.json.corrupt")));
    }
}
