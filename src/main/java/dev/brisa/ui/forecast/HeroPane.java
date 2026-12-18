package dev.brisa.ui.forecast;

import dev.brisa.domain.Condition;
import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import javafx.geometry.Pos;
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

    private static final String SKY_PREFIX = "sky-";

    private final Label place = new Label();
    private final Label temperature = new Label();
    private final Label condition = new Label();
    private final Label highLow = new Label();
    private final Label status = new Label();
    private final StackPane iconSlot = new StackPane();

    HeroPane() {
        getStyleClass().addAll("hero", SKY_PREFIX + "clear-day");

        place.getStyleClass().add("hero-place");
        temperature.getStyleClass().add("hero-temp");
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
        HBox.setHgrow(left, Priority.ALWAYS);
        getChildren().add(row);
    }

    void update(Weather weather, String refreshError, UnitFormatter units, TimeFormats times) {
        var forecast = weather.forecast();
        CurrentConditions now = forecast.current();

        setSky(now.code().condition(), now.isDay());
        place.setText(forecast.location().name());
        temperature.setText(units.temperature(now.temperature()));
        condition.setText(now.code().label());
        forecast.today().ifPresentOrElse(
            today -> highLow.setText("H: " + units.temperature(today.temperatureMax())
                + "   L: " + units.temperature(today.temperatureMin())),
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
    }

    private void setSky(Condition condition, boolean isDay) {
        getStyleClass().removeIf(c -> c.startsWith(SKY_PREFIX));
        getStyleClass().add(SKY_PREFIX + skyName(condition) + (isDay ? "-day" : "-night"));
    }

    static String skyName(Condition condition) {
        return switch (condition) {
            case CLEAR -> "clear";
            case PARTLY_CLOUDY -> "partly-cloudy";
            case CLOUDY, UNKNOWN -> "cloudy";
            case FOG -> "fog";
            case DRIZZLE, RAIN, FREEZING_RAIN -> "rain";
            case SNOW -> "snow";
            case THUNDERSTORM -> "storm";
        };
    }
}
