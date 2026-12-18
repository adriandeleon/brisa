package dev.brisa.app;

import dev.brisa.domain.Location;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.shell.AppShell;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

import java.time.ZoneId;

/// Application entry point.
public final class BrisaApp extends Application {

    private static final double DEFAULT_WIDTH = 1120;
    private static final double DEFAULT_HEIGHT = 760;

    /// Shown until saved locations exist (milestone 4).
    static final Location DEFAULT_LOCATION = new Location(3117735, "Madrid", "Madrid", "Spain", "ES",
        40.4165, -3.70256, ZoneId.of("Europe/Madrid"));

    private WeatherService weatherService;

    @Override
    public void start(Stage stage) {
        weatherService = WeatherService.createDefault();
        var themes = new ThemeController();
        var forecast = new ForecastViewModel(weatherService);
        var shell = new AppShell(themes, forecast);

        var scene = new Scene(shell, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN), forecast::refresh);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F5), forecast::refresh);

        stage.setTitle("Brisa");
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        stage.setScene(scene);
        stage.show();

        forecast.load(DEFAULT_LOCATION, false);
    }

    @Override
    public void stop() {
        if (weatherService != null) {
            weatherService.close();
        }
    }

    public static void main(String[] args) {
        launch(BrisaApp.class, args);
    }
}
