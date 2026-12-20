package dev.brisa.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/// The app's version, from `dev/brisa/version.properties`, which Maven fills in from the
/// pom at build time. A resource rather than the module descriptor's version, so it reads
/// the same on the JVM and in the GraalVM native image (where the file is registered in
/// the reachability metadata).
public final class AppVersion {

    private static final String UNKNOWN = "unknown";
    private static final String VERSION = load();

    private AppVersion() {}

    /// e.g. "0.10.0", or "unknown" if the build didn't provide it.
    public static String current() {
        return VERSION;
    }

    private static String load() {
        try (InputStream in = AppVersion.class.getResourceAsStream("/dev/brisa/version.properties")) {
            if (in == null) {
                return UNKNOWN;
            }
            var properties = new Properties();
            properties.load(in);
            String version = properties.getProperty("version", "").strip();
            // Unfiltered (run from sources without Maven's resource processing).
            return version.isEmpty() || version.startsWith("${") ? UNKNOWN : version;
        } catch (IOException e) {
            return UNKNOWN;
        }
    }
}
