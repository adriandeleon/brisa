package dev.brisa.app;

import dev.brisa.data.GeocodingClient;
import dev.brisa.data.JdkHttpTransport;
import dev.brisa.service.LocationStore;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationsViewModel;
import dev.brisa.ui.shell.AppShell;
import dev.brisa.util.AppDirs;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/// Application entry point.
public final class BrisaApp extends Application {

    private static final double DEFAULT_WIDTH = 1120;
    private static final double DEFAULT_HEIGHT = 760;
    private static final int SEARCH_RESULTS = 10;

    private WeatherService weatherService;
    private ExecutorService searchExecutor;

    @Override
    public void start(Stage stage) {
        weatherService = WeatherService.createDefault();
        searchExecutor = Executors.newVirtualThreadPerTaskExecutor();

        var geocoding = new GeocodingClient(new JdkHttpTransport());
        var locations = new LocationsViewModel(
            new LocationStore(AppDirs.current().config().resolve("locations.json")),
            query -> geocoding.search(query, SEARCH_RESULTS, Locale.getDefault()),
            location -> weatherService.loadAsync(location, false),
            searchExecutor,
            Platform::runLater);
        var forecast = new ForecastViewModel(weatherService);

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

        var themes = new ThemeController();
        var shell = new AppShell(themes, forecast, locations);

        var scene = new Scene(shell, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN), forecast::refresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F5), forecast::refresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), shell::focusSearch);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.L, KeyCombination.SHORTCUT_DOWN), shell::focusSearch);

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
    }

    @Override
    public void stop() {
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
