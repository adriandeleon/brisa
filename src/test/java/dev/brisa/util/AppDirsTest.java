package dev.brisa.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppDirsTest {

    /// Absolute on the OS running the tests (`/` or a drive like `D:\`): `AppDirs` only takes
    /// an absolute path, and `/tmp/c` is not one on Windows.
    private static final Path ROOT = Path.of("").toAbsolutePath().getRoot();
    private static final Path HOME = ROOT.resolve("home/u");
    private static final Path TMP_C = ROOT.resolve("tmp/c");
    private static final Path SMOKE = ROOT.resolve("tmp/smoke");

    @Test
    void linuxDefaultsAndXdg() {
        var plain = AppDirs.resolve("Linux", Map.of(), HOME);
        assertEquals(HOME.resolve(".cache/brisa"), plain.cache());
        assertEquals(HOME.resolve(".config/brisa"), plain.config());

        var xdg = AppDirs.resolve("Linux", Map.of("XDG_CACHE_HOME", TMP_C.toString(), "XDG_CONFIG_HOME", "relative"), HOME);
        assertEquals(TMP_C.resolve("brisa"), xdg.cache());
        assertEquals(HOME.resolve(".config/brisa"), xdg.config(), "relative XDG paths are ignored");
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

    @Test
    void configDirOverrideWinsOnEveryOs() {
        for (var os : new String[]{"Linux", "Mac OS X", "Windows 11"}) {
            var dirs = AppDirs.resolve(os, Map.of("BRISA_CONFIG_DIR", SMOKE.toString()), HOME);
            assertEquals(SMOKE, dirs.config(), os);
            assertEquals(SMOKE.resolve("cache"), dirs.cache(), os);
        }
        var relative = AppDirs.resolve("Linux", Map.of("BRISA_CONFIG_DIR", "smoke"), HOME);
        assertEquals(HOME.resolve(".config/brisa"), relative.config(), "relative paths are ignored");
    }
}
