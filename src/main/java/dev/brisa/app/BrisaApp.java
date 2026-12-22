package dev.brisa.app;

import dev.brisa.data.GeocodingClient;
import dev.brisa.data.JdkHttpTransport;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.LocationStore;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationsViewModel;
import dev.brisa.ui.settings.Shortcuts;
import dev.brisa.ui.shell.AppShell;
import dev.brisa.util.AppDirs;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

/// Application entry point: wires services, view models and the window together.
public final class BrisaApp extends Application {

    private static final double DEFAULT_WIDTH = 1120;
    private static final double DEFAULT_HEIGHT = 760;
    private static final int SEARCH_RESULTS = 10;
    /// Matches the cache TTL, so each tick refetches exactly what has expired.
    private static final Duration REFRESH_INTERVAL = Duration.minutes(15);
    private static final Duration WINDOW_SAVE_DELAY = Duration.seconds(1);
    private static final Duration SCREENSHOT_TIMEOUT = Duration.seconds(30);

    private WeatherService weatherService;
    private ExecutorService searchExecutor;
    private Timeline refreshTimer;
    private TrayController trayController;
    private MainWindow window;
    private WindowStateStore windowStates;

    @Override
    public void start(Stage stage) {
        var dirs = AppDirs.current();
        var locale = Locale.getDefault(Locale.Category.FORMAT);
        var settings = new AppSettings(new SettingsStore(dirs.config().resolve("settings.json"),
            Settings.defaults(Locale.getDefault())));

        var themes = new ThemeController();
        themes.familyProperty().bindBidirectional(settings.themeProperty());
        themes.appearanceProperty().bindBidirectional(settings.appearanceProperty());

        weatherService = WeatherService.createDefault();
        searchExecutor = Executors.newVirtualThreadPerTaskExecutor();

        var geocoding = new GeocodingClient(new JdkHttpTransport());
        var locations = new LocationsViewModel(
            new LocationStore(dirs.config().resolve("locations.json")),
            query -> geocoding.search(query, SEARCH_RESULTS, Locale.getDefault()),
            location -> weatherService.loadAsync(location, false),
            searchExecutor,
            Platform::runLater);

        var forecast = new ForecastViewModel(weatherService);
        forecast.formatterProperty().bind(Bindings.createObjectBinding(
            () -> UnitFormatter.of(settings.unitsProperty().get(), settings.temperatureProperty().get(),
                settings.primaryTemperatureProperty().get(), locale),
            settings.unitsProperty(), settings.temperatureProperty(), settings.primaryTemperatureProperty()));
        forecast.timeFormatsProperty().bind(Bindings.createObjectBinding(
            () -> new TimeFormats(locale, settings.hourCycleProperty().get()), settings.hourCycleProperty()));
        // The app's own switch, or the system's accessibility preference.
        forecast.reduceMotionProperty().bind(
            settings.reduceMotionProperty().or(Platform.getPreferences().reducedMotionProperty()));
        forecast.dayDetailProperty().bind(settings.dayDetailProperty());
        forecast.detailTilesProperty().bind(settings.detailTilesProperty());

        // The forecast screen follows the selected place, and feeds fresh data back to its sidebar card.
        locations.selectedProperty().addListener((_, _, place) -> {
            if (place == null) {
                forecast.clear();
            } else {
                forecast.load(place, false);
            }
        });
        forecast.weatherProperty().addListener((_, _, weather) -> {
            if (weather != null) {
                locations.updateSummary(weather);
            }
        });

        var scene = new Scene(new Region(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        window = new MainWindow(stage, scene, settings.integratedTitleBarProperty(), themes.darkProperty());
        var trayProblem = new SimpleStringProperty("");
        var shell = new AppShell(settings, forecast, locations, window.integratedProperty(), trayProblem,
            url -> getHostServices().showDocument(url));
        scene.setRoot(shell);
        installShortcuts(scene, shell);
        windowStates = new WindowStateStore(dirs.config().resolve("window.json"));
        window.show(windowStates.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        // Saved as it changes, not only on quitting: logging out or a SIGTERM ends the
        // process without stop(). A second's quiet after a drag, or at once on hiding.
        var saveSoon = new PauseTransition(WINDOW_SAVE_DELAY);
        saveSoon.setOnFinished(_ -> saveWindowState());
        window.setOnStateChanged(now -> {
            if (now) {
                saveSoon.stop();
                saveWindowState();
            } else {
                saveSoon.playFromStart();
            }
        });

        trayController = new TrayController(settings, forecast, window);
        trayProblem.bind(trayController.problemProperty());
        trayController.start();

        // Restoring selects the saved place, and the selection listener above loads its
        // forecast; loading it here as well would fetch everything twice.
        locations.restore();
        if (locations.selectedProperty().get() == null) {
            shell.focusSearch();
        }

        installLaunchHooks(scene, () -> forecast.weatherProperty().get() != null
            && locations.summaries().size() >= locations.saved().size());

        refreshTimer = new Timeline(new KeyFrame(REFRESH_INTERVAL, _ -> {
            forecast.revalidate();
            locations.refreshSummaries();
        }));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    /// Hooks for the release pipeline, inert unless their system property is set:
    ///
    /// - `-Dbrisa.smokeTest=<file>`, or the `BRISA_SMOKE_TEST` environment variable (a native
    ///   image reads no `JAVA_TOOL_OPTIONS`): two seconds after the window is showing, write
    ///   `window-shown` to the file and quit (scripts/smoke-test.sh checks a packaged app this
    ///   way). The pause lets the tray icon come up when the settings turn it on, so a smoke
    ///   test also proves the tray starts and goes away cleanly.
    /// - `-Dbrisa.aotTrain=1`: quit after 2.5 s, so scripts/aot-train.sh can record which
    ///   classes a start loads into the JDK's ahead-of-time cache.
    /// - `-Dbrisa.screenshot=<file.png>`: once the forecast and every saved place's card have
    ///   loaded (`ready`), and a moment more for transitions to finish, write
    ///   the window's contents to the file and quit (scripts/screenshots.sh, for the README).
    private static void installLaunchHooks(Scene scene, BooleanSupplier ready) {
        var smokeFile = System.getProperty("brisa.smokeTest", System.getenv("BRISA_SMOKE_TEST"));
        if (smokeFile != null && !smokeFile.isBlank()) {
            var done = new PauseTransition(Duration.seconds(2));
            done.setOnFinished(_ -> {
                try {
                    Files.writeString(Path.of(smokeFile), "window-shown\n");
                } catch (IOException e) {
                    System.err.println("Smoke test: could not write " + smokeFile + ": " + e.getMessage());
                }
                Platform.exit();
            });
            done.play();
        }
        var screenshot = System.getProperty("brisa.screenshot", "");
        if (!screenshot.isBlank()) {
            long deadline = System.nanoTime() + (long) (SCREENSHOT_TIMEOUT.toMillis() * 1_000_000);
            var shoot = new PauseTransition(Duration.seconds(1)); // let fades and the sky settle
            shoot.setOnFinished(_ -> {
                try {
                    Screenshot.write(scene, Path.of(screenshot));
                } catch (IOException e) {
                    System.err.println("Screenshot: could not write " + screenshot + ": " + e.getMessage());
                }
                Platform.exit();
            });
            var poll = new Timeline();
            poll.getKeyFrames().add(new KeyFrame(Duration.millis(250), _ -> {
                if (ready.getAsBoolean()) {
                    poll.stop();
                    shoot.play();
                } else if (System.nanoTime() > deadline) {
                    poll.stop();
                    System.err.println("Screenshot: the weather didn't load within " + (long) SCREENSHOT_TIMEOUT.toSeconds() + " s");
                    Platform.exit();
                }
            }));
            poll.setCycleCount(Timeline.INDEFINITE);
            poll.play();
        }
        var aotTrain = System.getProperty("brisa.aotTrain", "");
        if (aotTrain.equals("1") || aotTrain.equalsIgnoreCase("true")) {
            var stop = new PauseTransition(Duration.seconds(2.5));
            stop.setOnFinished(_ -> Platform.exit());
            stop.play();
        }
    }

    /// Registers the shortcuts the menus don't handle: secondary combinations of the
    /// global actions (the primary ones are menu accelerators) and Ctrl+1…9.
    private static void installShortcuts(Scene scene, AppShell shell) {
        for (var shortcut : Shortcuts.GLOBAL) {
            for (var keys : shortcut.keys().subList(1, shortcut.keys().size())) {
                scene.getAccelerators().put(keys, () -> shell.perform(shortcut.action()));
            }
        }
        KeyCode[] digits = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4, KeyCode.DIGIT5,
            KeyCode.DIGIT6, KeyCode.DIGIT7, KeyCode.DIGIT8, KeyCode.DIGIT9};
        for (int i = 0; i < digits.length; i++) {
            int index = i;
            scene.getAccelerators().put(new KeyCodeCombination(digits[i], KeyCombination.SHORTCUT_DOWN),
                () -> shell.selectPlace(index));
        }
    }

    private void saveWindowState() {
        if (window == null) {
            return;
        }
        try {
            windowStates.save(window.state());
        } catch (IOException | IllegalArgumentException e) {
            System.getLogger(BrisaApp.class.getName())
                .log(System.Logger.Level.WARNING, "Could not save the window position: " + e.getMessage());
        }
    }

    @Override
    public void stop() {
        // First and synchronously: endAwtIfStuck below may end the process soon after.
        saveWindowState();
        if (trayController != null) {
            trayController.dispose();
        }
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
        if (searchExecutor != null) {
            searchExecutor.shutdownNow();
        }
        if (weatherService != null) {
            weatherService.close();
        }
        endAwtIfStuck();
    }

    /// With AWT started for the tray (Windows and macOS, see [Launcher]), the native macOS
    /// image does not end once JavaFX has quit: StaticFX keeps the main thread in AppKit's
    /// run loop while anything is alive, and AWT's own threads stay (the fifth 0.10.0 dry
    /// run hung there with the tray already removed). A daemon thread ends the process if it
    /// is still running two seconds later; a normal exit never waits for it.
    private static void endAwtIfStuck() {
        if (!"false".equals(System.getProperty("java.awt.headless"))) {
            return;
        }
        Thread.ofPlatform().daemon().name("brisa-exit").start(() -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                return;
            }
            System.exit(0);
        });
    }

    public static void main(String[] args) {
        Launcher.main(args);
    }
}
