package dev.brisa.util;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/// Platform-appropriate locations for cache and configuration files.
///
/// | OS      | Cache                         | Config                              |
/// |---------|-------------------------------|-------------------------------------|
/// | Linux   | `$XDG_CACHE_HOME/brisa`       | `$XDG_CONFIG_HOME/brisa`            |
/// | macOS   | `~/Library/Caches/Brisa`      | `~/Library/Application Support/Brisa` |
/// | Windows | `%LOCALAPPDATA%\Brisa\Cache`  | `%APPDATA%\Brisa`                   |
///
/// `BRISA_CONFIG_DIR` (an absolute path) overrides both on every OS: config goes there
/// and the cache under its `cache` folder. The release's smoke test and AOT training use
/// it to start from a fresh, throw-away profile.
public record AppDirs(Path cache, Path config) {

    public static AppDirs current() {
        return resolve(System.getProperty("os.name", ""), System.getenv(),
            Path.of(System.getProperty("user.home")));
    }

    static AppDirs resolve(String osName, Map<String, String> env, Path home) {
        String override = env.get("BRISA_CONFIG_DIR");
        if (override != null && !override.isBlank() && Path.of(override).isAbsolute()) {
            var dir = Path.of(override);
            return new AppDirs(dir.resolve("cache"), dir);
        }
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("mac")) {
            var library = home.resolve("Library");
            return new AppDirs(library.resolve("Caches/Brisa"), library.resolve("Application Support/Brisa"));
        }
        if (os.startsWith("windows")) {
            var local = envPath(env, "LOCALAPPDATA", home.resolve("AppData/Local"));
            var roaming = envPath(env, "APPDATA", home.resolve("AppData/Roaming"));
            return new AppDirs(local.resolve("Brisa/Cache"), roaming.resolve("Brisa"));
        }
        var cache = envPath(env, "XDG_CACHE_HOME", home.resolve(".cache"));
        var config = envPath(env, "XDG_CONFIG_HOME", home.resolve(".config"));
        return new AppDirs(cache.resolve("brisa"), config.resolve("brisa"));
    }

    /// Uses an env var only if it is set to an absolute path (per the XDG spec).
    private static Path envPath(Map<String, String> env, String name, Path fallback) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        Path path = Path.of(value);
        return path.isAbsolute() ? path : fallback;
    }
}
