package dev.brisa.tray;

import dev.brisa.util.Messages;
import java.awt.GraphicsEnvironment;
import java.util.Locale;
import java.util.Optional;

/// Backend chooser. Linux speaks StatusNotifierItem over D-Bus only: AWT's tray there
/// is XEmbed, which GNOME dropped and Wayland never had. Windows and macOS use AWT.
///
/// No tray is a normal outcome (stock GNOME without the AppIndicator extension); the
/// app works without one, but the reason is reported so "close to tray" not hiding the
/// window is explained rather than looking like a bug.
public final class Trays {

    private static final System.Logger LOG = System.getLogger(Trays.class.getName());

    /// A tray, or the one-line reason there is none.
    public record Attempt(Optional<BrisaTray> tray, String reason) {
        static Attempt of(BrisaTray tray) {
            return new Attempt(Optional.of(tray), "");
        }

        static Attempt none(String reason) {
            return new Attempt(Optional.empty(), reason);
        }
    }

    private Trays() {}

    /// Whether AWT must be headful for the tray: only when a tray is wanted and the
    /// platform's tray is AWT's (everything but Linux). `BrisaApp.main` decides
    /// `java.awt.headless` from this before any AWT class loads. On macOS a live AWT
    /// competes with JavaFX for the AppKit run loop, so it stays headless otherwise.
    public static boolean needsAwt(boolean trayWanted, String osName) {
        return trayWanted && !isLinux(osName);
    }

    static boolean isLinux(String osName) {
        return osName != null && osName.toLowerCase(Locale.ROOT).contains("linux");
    }

    /// May block briefly (D-Bus or AWT start-up): call from a background thread.
    public static Attempt create(TrayActions actions) {
        String os = System.getProperty("os.name", "");
        if (isLinux(os)) {
            try {
                return Attempt.of(new SniTray(actions));
            } catch (Exception | LinkageError e) {
                LOG.log(System.Logger.Level.INFO, "SNI tray unavailable: " + e.getMessage());
                return Attempt.none(message(e));
            }
        }
        // Switched on while running: AWT's headless mode was fixed at launch.
        if (GraphicsEnvironment.isHeadless()) {
            return Attempt.none(Messages.get("tray.problem.restart"));
        }
        try {
            return Attempt.of(new AwtTray(actions));
        } catch (Throwable t) {
            LOG.log(System.Logger.Level.INFO, "AWT tray unavailable: " + t.getMessage());
            return Attempt.none(message(t));
        }
    }

    private static String message(Throwable t) {
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }
}
