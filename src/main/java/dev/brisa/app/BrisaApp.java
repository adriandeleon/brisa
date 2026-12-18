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
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/// Application entry point: wires services, view models and the window together.
public final class BrisaApp extends Application {

    private static final double DEFAULT_WIDTH = 1120;
    private static final double DEFAULT_HEIGHT = 760;
    private static final int SEARCH_RESULTS = 10;
    /// Matches the cache TTL, so each tick refetches exactly what has expired.
    private static final Duration REFRESH_INTERVAL = Duration.minutes(15);

    private WeatherService weatherService;
    private ExecutorService searchExecutor;
    private Timeline refreshTimer;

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
            () -> new UnitFormatter(settings.unitsProperty().get(), locale), settings.unitsProperty()));
        forecast.timeFormatsProperty().bind(Bindings.createObjectBinding(
            () -> new TimeFormats(locale, settings.hourCycleProperty().get()), settings.hourCycleProperty()));
        forecast.reduceMotionProperty().bind(settings.reduceMotionProperty());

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

        var shell = new AppShell(settings, forecast, locations, url -> getHostServices().showDocument(url));
        var scene = new Scene(shell, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        installShortcuts(scene, shell, forecast, locations);

        stage.setTitle("Brisa");
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        stage.setScene(scene);
        stage.show();

        locations.restore();
        var selected = locations.selectedProperty().get();
        if (selected != null) {
            forecast.load(selected, false);
        } else {
            shell.focusSearch();
        }

        refreshTimer = new Timeline(new KeyFrame(REFRESH_INTERVAL, _ -> {
            forecast.revalidate();
            locations.refreshSummaries();
        }));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    private static void installShortcuts(Scene scene, AppShell shell, ForecastViewModel forecast,
                                         LocationsViewModel locations) {
        for (var shortcut : Shortcuts.GLOBAL) {
            Runnable action = switch (shortcut.action()) {
                case SEARCH -> shell::focusSearch;
                case REFRESH -> forecast::refresh;
                case PREVIOUS_PLACE -> () -> locations.selectOffset(-1);
                case NEXT_PLACE -> () -> locations.selectOffset(1);
                case TOGGLE_SIDEBAR -> shell::toggleSidebar;
                case PREFERENCES -> shell::showPreferences;
                case SHORTCUTS -> shell::showShortcuts;
                case QUIT -> Platform::exit;
            };
            boolean worksInDialogs = shortcut.action() == Shortcuts.Action.QUIT;
            for (var keys : shortcut.keys()) {
                scene.getAccelerators().put(keys, () -> {
                    if (worksInDialogs || !shell.isOverlayShown()) {
                        action.run();
                    }
                });
            }
        }
        KeyCode[] digits = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4, KeyCode.DIGIT5,
            KeyCode.DIGIT6, KeyCode.DIGIT7, KeyCode.DIGIT8, KeyCode.DIGIT9};
        for (int i = 0; i < digits.length; i++) {
            int index = i;
            scene.getAccelerators().put(new KeyCodeCombination(digits[i], KeyCombination.SHORTCUT_DOWN), () -> {
                if (!shell.isOverlayShown()) {
                    locations.selectIndex(index);
                }
            });
        }
    }

    @Override
    public void stop() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
        if (searchExecutor != null) {
            searchExecutor.shutdownNow();
        }
        if (weatherService != null) {
            weatherService.close();
        }
    }

    public static void main(String[] args) {
        launch(BrisaApp.class, args);
    }
}
