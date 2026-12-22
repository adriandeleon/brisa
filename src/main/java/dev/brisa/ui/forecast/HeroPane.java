package dev.brisa.ui.forecast;

import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.Sky;
import dev.brisa.ui.TemperatureLabel;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import dev.brisa.util.Messages;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.ZonedDateTime;

/// macOS-style hero: place, big temperature, condition and high/low over a sky
/// gradient chosen by condition and time of day, with a [SkyAnimation] behind it.
///
/// The "Updated … ago" line is rewritten every minute, so it doesn't go stale
/// between the app's 15-minute refreshes.
final class HeroPane extends StackPane {

    private static final Duration STATUS_TICK = Duration.minutes(1);

    private final Label place = new Label();
    private final TemperatureLabel temperature = new TemperatureLabel("hero-temp", Pos.BASELINE_LEFT);
    private final Label condition = new Label();
    private final Label highLow = new Label();
    private final Label status = new Label();
    private final StackPane iconSlot = new StackPane();
    private final SkyAnimation sky = new SkyAnimation();

    private Weather weather;
    private String refreshError;
    private TimeFormats times;
    private String spokenHighLow = "";

    HeroPane() {
        getStyleClass().add("hero");

        place.getStyleClass().add("hero-place");
        condition.getStyleClass().add("hero-condition");
        highLow.getStyleClass().add("hero-high-low");
        status.getStyleClass().add("hero-status");

        var text = new VBox(place, temperature, condition, highLow);
        text.getStyleClass().add("hero-text");

        var spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        var left = new VBox(text, spacer, status);

        iconSlot.getStyleClass().add("hero-icon");
        iconSlot.setAlignment(Pos.TOP_RIGHT);

        var row = new HBox(left, iconSlot);
        row.getStyleClass().add("hero-content");
        HBox.setHgrow(left, Priority.ALWAYS);
        getChildren().addAll(sky, row);
        setFocusTraversable(true);
        setAccessibleRole(AccessibleRole.TEXT);

        var tick = new Timeline(new KeyFrame(STATUS_TICK, _ -> updateStatus()));
        tick.setCycleCount(Timeline.INDEFINITE);
        tick.play();
    }

    void setAnimated(boolean animated) {
        sky.setAnimated(animated);
    }

    /// Whether the hero is within the visible part of the forecast's scroll pane;
    /// the sky stops animating while it isn't.
    void setInView(boolean inView) {
        sky.setInView(inView);
    }

    /// Whether the sky behind the hero is animating (for tests).
    boolean isSkyAnimating() {
        return sky.isRunning();
    }

    void update(Weather weather, String refreshError, UnitFormatter units, TimeFormats times) {
        var forecast = weather.forecast();
        CurrentConditions now = forecast.current();

        Sky.apply(this, now.code().condition(), now.isDay());
        sky.set(now.code().condition(), now.isDay());
        place.setText(forecast.location().name());
        temperature.set(units, now.temperature());
        condition.setText(now.code().label());
        spokenHighLow = forecast.today().map(today -> Messages.format("hero.highLow.spoken",
            units.temperatures(today.temperatureMax()), units.temperatures(today.temperatureMin()))).orElse("");
        highLow.setText(forecast.today().map(today -> Messages.format("hero.highLow",
            units.temperatures(today.temperatureMax()), units.temperatures(today.temperatureMin()))).orElse(""));
        iconSlot.getChildren().setAll(WeatherIcon.node(now.code(), now.isDay(), 96));

        this.weather = weather;
        this.refreshError = refreshError;
        this.times = times;
        updateStatus();
    }

    private void updateStatus() {
        if (weather == null) {
            return;
        }
        var forecast = weather.forecast();
        var updated = times.since(weather.updatedAt().atZone(times.userZone()), ZonedDateTime.now(times.userZone()));
        if (refreshError != null) {
            status.setText(Messages.format("hero.status.refreshFailed", updated));
        } else if (weather.stale()) {
            status.setText(Messages.format("hero.status.offline", updated));
        } else {
            status.setText(Messages.format("hero.status.updated", updated));
        }

        setAccessibleText(String.join(". ",
            Messages.format("hero.accessible.now", forecast.location().name(), temperature.text()),
            condition.getText(),
            spokenHighLow,
            status.getText()));
    }
}
