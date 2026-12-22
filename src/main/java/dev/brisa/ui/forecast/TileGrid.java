package dev.brisa.ui.forecast;

import dev.brisa.domain.Compass;
import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.TimeFormats;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.weathericons.WeatherIcons;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;

/// Grid of condition tiles that reflows to fill the available width.
final class TileGrid extends TilePane {

    private static final double MIN_TILE = 168;
    private static final double GAP = 12;

    TileGrid() {
        getStyleClass().add("tile-grid");
        setHgap(GAP);
        setVgap(GAP);
        setPrefColumns(2);
        setPrefTileHeight(150);
        setMinWidth(MIN_TILE);
        widthProperty().addListener((_, _, w) -> fitColumns(w.doubleValue()));
    }

    private void fitColumns(double width) {
        double available = width - snappedLeftInset() - snappedRightInset();
        int columns = Math.max(1, (int) ((available + GAP) / (MIN_TILE + GAP)));
        // Round down with a pixel of slack so snapping can't push the last tile to a new row.
        setPrefTileWidth(Math.floor((available - GAP * (columns - 1)) / columns) - 1);
        // TilePane computes its preferred height from prefColumns; keep it in sync or
        // the grid reserves height for rows that don't exist.
        setPrefColumns(columns);
    }

    /// @param clock the current time at the place
    void update(Weather weather, LocalDateTime clock, UnitFormatter units, TimeFormats times) {
        var forecast = weather.forecast();
        var now = forecast.current();
        var today = forecast.day(clock.toLocalDate());

        var tiles = new ArrayList<Tile>();
        tiles.add(feelsLike(now, units));
        tiles.add(uv(now, today.map(DailyForecast::uvIndexMax).orElse(Double.NaN)));
        tiles.add(wind(now, units));
        today.ifPresent(d -> tiles.add(sun(d, forecast.day(clock.toLocalDate().plusDays(1)), clock, times)));
        tiles.add(precipitation(today.orElse(null), units));
        tiles.add(humidity(now, units));
        tiles.add(visibility(now, units));
        tiles.add(pressure(now, units));
        tiles.add(airQuality(weather));
        getChildren().setAll(tiles);
    }

    private static Tile feelsLike(CurrentConditions now, UnitFormatter units) {
        double diff = now.apparentTemperature() - now.temperature();
        String caption;
        if (Double.isNaN(diff) || Math.abs(diff) < 2) {
            caption = "Similar to the actual temperature.";
        } else if (diff < 0) {
            caption = now.windSpeed() >= 10 ? "Wind makes it feel colder." : "Feels colder than it is.";
        } else {
            caption = now.humidity() >= 60 ? "Humidity makes it feel warmer." : "Feels warmer than it is.";
        }
        var tile = new Tile(Feather.THERMOMETER, "Feels like", units.temperature(now.apparentTemperature()), null, caption);
        tile.addSecondaryValue(units.secondaryTemperature(now.apparentTemperature()));
        return tile;
    }

    private static Tile uv(CurrentConditions now, double maxToday) {
        double uv = now.uvIndex();
        String value = Double.isNaN(uv) ? UnitFormatter.MISSING : Long.toString(Math.round(uv));
        String caption = Double.isNaN(maxToday) ? "" : "Today's max: " + Math.round(maxToday) + ".";
        var tile = new Tile(Feather.SUN, "UV index", value, new LevelBar("uv", uv / 11.0), caption);
        tile.addLevel(uvLevel(uv));
        return tile;
    }

    static String uvLevel(double uv) {
        if (Double.isNaN(uv)) return "";
        long u = Math.round(uv);
        if (u <= 2) return "Low";
        if (u <= 5) return "Moderate";
        if (u <= 7) return "High";
        if (u <= 10) return "Very high";
        return "Extreme";
    }

    private static Tile wind(CurrentConditions now, UnitFormatter units) {
        var arrow = new FontIcon(Feather.ARROW_UP);
        arrow.getStyleClass().add("wind-arrow");
        // Bearing is where the wind comes from; the arrow points where it blows.
        arrow.setRotate(Double.isNaN(now.windDirection()) ? 0 : now.windDirection() + 180);
        arrow.setVisible(!Double.isNaN(now.windDirection()));
        var dial = new StackPane(arrow);
        dial.getStyleClass().add("wind-dial");

        String from = Compass.point(now.windDirection());
        String caption = "Gusts " + units.speed(now.windGusts()) + (from.isEmpty() ? "" : " · from " + from);
        return new Tile(Feather.WIND, "Wind", units.speed(now.windSpeed()), dial, caption);
    }

    /// @param tomorrow the next day's entry, for the next sunrise once the sun has set
    private static Tile sun(DailyForecast day, Optional<DailyForecast> tomorrow, LocalDateTime now,
                            TimeFormats times) {
        var sunrise = day.sunrise();
        var sunset = day.sunset();
        if (sunrise.isEmpty() || sunset.isEmpty()) {
            return new Tile(WeatherIcons.SUNRISE, "Sun", UnitFormatter.MISSING, null,
                "No sunrise or sunset today.");
        }
        String daylight = "Daylight " + TimeFormats.duration(Duration.between(sunrise.get(), sunset.get())) + ".";
        if (now.isBefore(sunrise.get())) {
            return new Tile(WeatherIcons.SUNRISE, "Sunrise", times.time(sunrise.get()), null,
                "Sunset " + times.time(sunset.get()) + ". " + daylight);
        }
        if (now.isBefore(sunset.get())) {
            return new Tile(WeatherIcons.SUNSET, "Sunset", times.time(sunset.get()), null,
                "Sunrise was " + times.time(sunrise.get()) + ". " + daylight);
        }
        // After sunset, look ahead to tomorrow's sunrise.
        var nextSunrise = tomorrow.flatMap(DailyForecast::sunrise);
        if (nextSunrise.isPresent()) {
            var nextSunset = tomorrow.flatMap(DailyForecast::sunset);
            String caption = "Sunset was " + times.time(sunset.get()) + "."
                + nextSunset.map(set -> " Daylight tomorrow "
                    + TimeFormats.duration(Duration.between(nextSunrise.get(), set)) + ".").orElse("");
            return new Tile(WeatherIcons.SUNRISE, "Sunrise", times.time(nextSunrise.get()), null, caption);
        }
        return new Tile(WeatherIcons.SUNSET, "Sunset", times.time(sunset.get()), null, daylight);
    }

    private static Tile precipitation(DailyForecast today, UnitFormatter units) {
        if (today == null) {
            return new Tile(WeatherIcons.RAINDROP, "Precipitation", UnitFormatter.MISSING, null, "");
        }
        String caption = Double.isNaN(today.precipitationProbabilityMax())
            ? "Expected today."
            : units.percent(today.precipitationProbabilityMax()) + " chance today.";
        return new Tile(WeatherIcons.RAINDROP, "Precipitation", units.precipitation(today.precipitationSum()),
            null, caption);
    }

    private static Tile humidity(CurrentConditions now, UnitFormatter units) {
        return new Tile(WeatherIcons.HUMIDITY, "Humidity", units.percent(now.humidity()), null,
            "The dew point is " + units.temperatures(now.dewPoint()) + " right now.");
    }

    private static Tile visibility(CurrentConditions now, UnitFormatter units) {
        double m = now.visibility();
        String caption;
        if (Double.isNaN(m)) caption = "";
        else if (m >= 10_000) caption = "It's perfectly clear.";
        else if (m >= 4_000) caption = "Slightly hazy.";
        else if (m >= 1_000) caption = "Reduced visibility.";
        else caption = "Poor visibility. Take care.";
        return new Tile(Feather.EYE, "Visibility", units.distance(m), null, caption);
    }

    private static Tile pressure(CurrentConditions now, UnitFormatter units) {
        return new Tile(WeatherIcons.BAROMETER, "Pressure", units.pressure(now.pressure()), null,
            "Mean sea-level pressure.");
    }

    private static Tile airQuality(Weather weather) {
        return weather.airQuality()
            .map(aq -> {
                var tile = new Tile(Feather.ACTIVITY, "Air quality",
                    Double.isNaN(aq.usAqi()) ? UnitFormatter.MISSING : Long.toString(Math.round(aq.usAqi())),
                    new LevelBar("aqi", aq.usAqi() / 300.0), "US AQI.");
                tile.addLevel(aq.category().label());
                return tile;
            })
            .orElseGet(() -> new Tile(Feather.ACTIVITY, "Air quality", UnitFormatter.MISSING, null,
                "Air quality data is unavailable."));
    }
}
