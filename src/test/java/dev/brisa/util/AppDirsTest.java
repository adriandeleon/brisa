package dev.brisa.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppDirsTest {

    private static final Path HOME = Path.of("/home/u");

    @Test
    void linuxDefaultsAndXdg() {
        var plain = AppDirs.resolve("Linux", Map.of(), HOME);
        assertEquals(Path.of("/home/u/.cache/brisa"), plain.cache());
        assertEquals(Path.of("/home/u/.config/brisa"), plain.config());

        var xdg = AppDirs.resolve("Linux", Map.of("XDG_CACHE_HOME", "/tmp/c", "XDG_CONFIG_HOME", "relative"), HOME);
        assertEquals(Path.of("/tmp/c/brisa"), xdg.cache());
        assertEquals(Path.of("/home/u/.config/brisa"), xdg.config(), "relative XDG paths are ignored");
    }

    @Test
    void macOs() {
        var dirs = AppDirs.resolve("Mac OS X", Map.of(), HOME);
        assertEquals(HOME.resolve("Library/Caches/Brisa"), dirs.cache());
        assertEquals(HOME.resolve("Library/Application Support/Brisa"), dirs.config());
    }

    @Test
    void windowsFallsBackWithoutEnv() {
        var dirs = AppDirs.resolve("Windows 11", Map.of(), HOME);
        assertEquals(HOME.resolve("AppData/Local/Brisa/Cache"), dirs.cache());
        assertEquals(HOME.resolve("AppData/Roaming/Brisa"), dirs.config());
    }
}
