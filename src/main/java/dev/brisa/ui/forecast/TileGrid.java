package dev.brisa.ui.forecast;

import dev.brisa.domain.Compass;
import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.TimeFormats;
import dev.brisa.util.Messages;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.weathericons.WeatherIcons;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;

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

    /// @param clock  the current time at the place
    /// @param hidden tiles the user switched off
    void update(Weather weather, LocalDateTime clock, UnitFormatter units, TimeFormats times,
                Set<DetailTile> hidden) {
        var forecast = weather.forecast();
        var now = forecast.current();
        var today = forecast.day(clock.toLocalDate());

        var tiles = new ArrayList<Tile>();
        for (var tile : DetailTile.values()) {
            if (hidden.contains(tile)) {
                continue;
            }
            switch (tile) {
                case FEELS_LIKE -> tiles.add(feelsLike(now, units));
                case UV -> tiles.add(uv(now, today.map(DailyForecast::uvIndexMax).orElse(Double.NaN), units));
                case WIND -> tiles.add(wind(now, units));
                case SUN -> today.ifPresent(d ->
                    tiles.add(sun(d, forecast.day(clock.toLocalDate().plusDays(1)), clock, times)));
                case PRECIPITATION -> tiles.add(precipitation(today.orElse(null), units));
                case HUMIDITY -> tiles.add(humidity(now, units));
                case VISIBILITY -> tiles.add(visibility(now, units));
                case PRESSURE -> tiles.add(pressure(now, units));
                case AIR_QUALITY -> tiles.add(airQuality(weather, units));
            }
        }
        getChildren().setAll(tiles);
        // With every tile off, the 10-day list takes the whole row (see ResponsiveRow).
        setVisible(!tiles.isEmpty());
        setManaged(!tiles.isEmpty());
    }

    private static Tile feelsLike(CurrentConditions now, UnitFormatter units) {
        double diff = now.apparentTemperature() - now.temperature();
        String caption;
        if (Double.isNaN(diff) || Math.abs(diff) < 2) {
            caption = Messages.get("tile.feelsLike.similar");
        } else if (diff < 0) {
            caption = now.windSpeed() >= 10 ? Messages.get("tile.feelsLike.windColder") : Messages.get("tile.feelsLike.colder");
        } else {
            caption = now.humidity() >= 60 ? Messages.get("tile.feelsLike.humidWarmer") : Messages.get("tile.feelsLike.warmer");
        }
        return new Tile(Feather.THERMOMETER, Messages.get("tile.feelsLike"), units.temperature(now.apparentTemperature()), null, caption);
    }

    private static Tile uv(CurrentConditions now, double maxToday, UnitFormatter units) {
        double uv = now.uvIndex();
        String value = Double.isNaN(uv) ? UnitFormatter.MISSING : units.whole(uv);
        String caption = Double.isNaN(maxToday) ? "" : Messages.format("tile.uv.max", units.whole(maxToday));
        var tile = new Tile(Feather.SUN, Messages.get("tile.uv"), value, new LevelBar("uv", uv / 11.0), caption);
        tile.addLevel(uvLevel(uv));
        return tile;
    }

    static String uvLevel(double uv) {
        if (Double.isNaN(uv)) return "";
        long u = Math.round(uv);
        if (u <= 2) return Messages.get("uv.low");
        if (u <= 5) return Messages.get("uv.moderate");
        if (u <= 7) return Messages.get("uv.high");
        if (u <= 10) return Messages.get("uv.veryHigh");
        return Messages.get("uv.extreme");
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
        String caption = from.isEmpty()
            ? Messages.format("tile.wind.gusts", units.speed(now.windGusts()))
            : Messages.format("tile.wind.gustsFrom", units.speed(now.windGusts()), from);
        return new Tile(Feather.WIND, Messages.get("tile.wind"), units.speed(now.windSpeed()), dial, caption);
    }

    /// @param tomorrow the next day's entry, for the next sunrise once the sun has set
    private static Tile sun(DailyForecast day, Optional<DailyForecast> tomorrow, LocalDateTime now,
                            TimeFormats times) {
        var sunrise = day.sunrise();
        var sunset = day.sunset();
        if (sunrise.isEmpty() || sunset.isEmpty()) {
            return new Tile(WeatherIcons.SUNRISE, Messages.get("tile.sun"), UnitFormatter.MISSING, null,
                Messages.get("tile.sun.none"));
        }
        String daylight = Messages.format("tile.sun.daylight",
            TimeFormats.duration(Duration.between(sunrise.get(), sunset.get())));
        if (now.isBefore(sunrise.get())) {
            return new Tile(WeatherIcons.SUNRISE, Messages.get("tile.sunrise"), times.time(sunrise.get()), null,
                Messages.format("tile.sun.sunsetAt", times.time(sunset.get()), daylight));
        }
        if (now.isBefore(sunset.get())) {
            return new Tile(WeatherIcons.SUNSET, Messages.get("tile.sunset"), times.time(sunset.get()), null,
                Messages.format("tile.sun.sunriseWas", times.time(sunrise.get()), daylight));
        }
        // After sunset, look ahead to tomorrow's sunrise.
        var nextSunrise = tomorrow.flatMap(DailyForecast::sunrise);
        if (nextSunrise.isPresent()) {
            var nextSunset = tomorrow.flatMap(DailyForecast::sunset);
            String caption = nextSunset
                .map(set -> Messages.format("tile.sun.sunsetWasDaylightTomorrow", times.time(sunset.get()),
                    TimeFormats.duration(Duration.between(nextSunrise.get(), set))))
                .orElseGet(() -> Messages.format("tile.sun.sunsetWas", times.time(sunset.get())));
            return new Tile(WeatherIcons.SUNRISE, Messages.get("tile.sunrise"), times.time(nextSunrise.get()), null, caption);
        }
        return new Tile(WeatherIcons.SUNSET, Messages.get("tile.sunset"), times.time(sunset.get()), null, daylight);
    }

    private static Tile precipitation(DailyForecast today, UnitFormatter units) {
        if (today == null) {
            return new Tile(WeatherIcons.RAINDROP, Messages.get("tile.precipitation"), UnitFormatter.MISSING, null, "");
        }
        String caption = Double.isNaN(today.precipitationProbabilityMax())
            ? Messages.get("tile.precipitation.expected")
            : Messages.format("tile.precipitation.chance", units.percent(today.precipitationProbabilityMax()));
        return new Tile(WeatherIcons.RAINDROP, Messages.get("tile.precipitation"), units.precipitation(today.precipitationSum()),
            null, caption);
    }

    private static Tile humidity(CurrentConditions now, UnitFormatter units) {
        return new Tile(WeatherIcons.HUMIDITY, Messages.get("tile.humidity"), units.percent(now.humidity()), null,
            Messages.format("tile.humidity.dewPoint", units.temperature(now.dewPoint())));
    }

    private static Tile visibility(CurrentConditions now, UnitFormatter units) {
        double m = now.visibility();
        String caption;
        if (Double.isNaN(m)) caption = "";
        else if (m >= 10_000) caption = Messages.get("tile.visibility.clear");
        else if (m >= 4_000) caption = Messages.get("tile.visibility.hazy");
        else if (m >= 1_000) caption = Messages.get("tile.visibility.reduced");
        else caption = Messages.get("tile.visibility.poor");
        return new Tile(Feather.EYE, Messages.get("tile.visibility"), units.distance(m), null, caption);
    }

    private static Tile pressure(CurrentConditions now, UnitFormatter units) {
        return new Tile(WeatherIcons.BAROMETER, Messages.get("tile.pressure"), units.pressure(now.pressure()), null,
            Messages.get("tile.pressure.caption"));
    }

    private static Tile airQuality(Weather weather, UnitFormatter units) {
        return weather.airQuality()
            .map(aq -> {
                var tile = new Tile(Feather.ACTIVITY, Messages.get("tile.airQuality"),
                    Double.isNaN(aq.usAqi()) ? UnitFormatter.MISSING : units.whole(aq.usAqi()),
                    new LevelBar("aqi", aq.usAqi() / 300.0), Messages.get("tile.airQuality.usAqi"));
                tile.addLevel(aq.category().label());
                return tile;
            })
            .orElseGet(() -> new Tile(Feather.ACTIVITY, Messages.get("tile.airQuality"), UnitFormatter.MISSING, null,
                Messages.get("tile.airQuality.unavailable")));
    }
}
