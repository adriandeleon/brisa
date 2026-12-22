package dev.brisa.ui.forecast;

import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.Sky;
import dev.brisa.ui.TemperatureLabel;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.ZonedDateTime;

/// macOS-style hero: place, big temperature, condition and high/low over a sky
/// gradient chosen by condition and time of day. Animation arrives in milestone 5.
final class HeroPane extends StackPane {

    private final Label place = new Label();
    private final TemperatureLabel temperature = new TemperatureLabel("hero-temp", Pos.BASELINE_LEFT);
    private final Label condition = new Label();
    private final Label highLow = new Label();
    private final Label status = new Label();
    private final StackPane iconSlot = new StackPane();
    private final SkyAnimation sky = new SkyAnimation();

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
    }

    void setAnimated(boolean animated) {
        sky.setAnimated(animated);
    }

    void update(Weather weather, String refreshError, UnitFormatter units, TimeFormats times) {
        var forecast = weather.forecast();
        CurrentConditions now = forecast.current();

        Sky.apply(this, now.code().condition(), now.isDay());
        sky.set(now.code().condition(), now.isDay());
        place.setText(forecast.location().name());
        temperature.set(units, now.temperature());
        condition.setText(now.code().label());
        forecast.today().ifPresentOrElse(
            today -> highLow.setText("H: " + units.temperatures(today.temperatureMax())
                + "   L: " + units.temperatures(today.temperatureMin())),
            () -> highLow.setText(""));
        iconSlot.getChildren().setAll(WeatherIcon.node(now.code(), now.isDay(), 96));

        var updated = times.since(weather.updatedAt().atZone(times.userZone()), ZonedDateTime.now(times.userZone()));
        if (refreshError != null) {
            status.setText("Couldn't refresh · updated " + updated);
        } else if (weather.stale()) {
            status.setText("Offline · updated " + updated);
        } else {
            status.setText("Updated " + updated);
        }

        setAccessibleText(String.join(". ",
            forecast.location().name() + ", now " + temperature.text(),
            condition.getText(),
            highLow.getText().replace("H:", "High").replace("L:", "low"),
            status.getText()));
    }
}
