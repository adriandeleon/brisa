package dev.brisa.app;

import dev.brisa.tray.Trays;
import dev.brisa.util.AppDirs;
import javafx.application.Application;

import java.util.Locale;

/// Process entry point. A plain class rather than the [Application] subclass, so Brisa
/// also starts from the classpath (the `java` launcher refuses an `Application` main
/// class there) and as a GraalVM native image.
public final class Launcher {

    private Launcher() {}

    public static void main(String[] args) {
        // Before any AWT class loads. Brisa uses AWT only for the Windows and macOS tray;
        // elsewhere it stays headless (on macOS a live AWT competes with JavaFX for the
        // AppKit run loop). Read once here, so switching the tray on there needs a restart.
        var early = new SettingsStore(AppDirs.current().config().resolve("settings.json"),
            Settings.defaults(Locale.getDefault())).load();
        boolean awt = Trays.needsAwt(early.trayIcon(), System.getProperty("os.name"));
        System.setProperty("java.awt.headless", String.valueOf(!awt));

        Application.launch(BrisaApp.class, args);
    }
}
