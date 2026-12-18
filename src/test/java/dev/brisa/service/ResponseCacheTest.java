package dev.brisa.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseCacheTest {

    @TempDir
    Path dir;

    @Test
    void roundTripsBodyAndSaveTime() throws Exception {
        var clock = new MutableClock(Instant.parse("2026-12-17T10:00:00Z"));
        var cache = new ResponseCache(dir.resolve("nested"), clock);

        assertTrue(cache.read("k").isEmpty());

        cache.write("k", "{\"a\":1}");
        clock.advance(Duration.ofMinutes(5));
        cache.write("other", "{}");

        var entry = cache.read("k").orElseThrow();
        assertEquals("{\"a\":1}", entry.body());
        assertEquals(Instant.parse("2026-12-17T10:00:00Z"), entry.savedAt());

        try (var files = Files.list(dir.resolve("nested"))) {
            assertEquals(2, files.count(), "no temp files left behind");
        }

        cache.delete("k");
        assertTrue(cache.read("k").isEmpty());
    }

    @Test
    void rejectsPathTraversalKeys() {
        var cache = new ResponseCache(dir, new MutableClock(Instant.EPOCH));
        assertThrows(IllegalArgumentException.class, () -> cache.write("../evil", "x"));
    }
}
