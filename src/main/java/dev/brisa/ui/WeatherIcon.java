package dev.brisa.ui;

import dev.brisa.domain.WeatherCode;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.weathericons.WeatherIcons;

/// Maps WMO weather codes to Weather Icons glyphs, with day/night variants.
public final class WeatherIcon {

    private WeatherIcon() {}

    public static Ikon of(WeatherCode code, boolean isDay) {
        return switch (code) {
            case CLEAR_SKY -> isDay ? WeatherIcons.DAY_SUNNY : WeatherIcons.NIGHT_CLEAR;
            case MAINLY_CLEAR -> isDay ? WeatherIcons.DAY_SUNNY_OVERCAST : WeatherIcons.NIGHT_ALT_PARTLY_CLOUDY;
            case PARTLY_CLOUDY -> isDay ? WeatherIcons.DAY_CLOUDY : WeatherIcons.NIGHT_ALT_CLOUDY;
            case OVERCAST -> WeatherIcons.CLOUDY;
            case FOG, RIME_FOG -> isDay ? WeatherIcons.DAY_FOG : WeatherIcons.NIGHT_FOG;
            case DRIZZLE_LIGHT, DRIZZLE_MODERATE, DRIZZLE_DENSE ->
                isDay ? WeatherIcons.DAY_SPRINKLE : WeatherIcons.NIGHT_ALT_SPRINKLE;
            case FREEZING_DRIZZLE_LIGHT, FREEZING_DRIZZLE_DENSE, FREEZING_RAIN_LIGHT, FREEZING_RAIN_HEAVY ->
                isDay ? WeatherIcons.DAY_SLEET : WeatherIcons.NIGHT_ALT_SLEET;
            case RAIN_SLIGHT -> isDay ? WeatherIcons.DAY_RAIN : WeatherIcons.NIGHT_ALT_RAIN;
            case RAIN_MODERATE, RAIN_HEAVY -> WeatherIcons.RAIN;
            case SNOW_SLIGHT, SNOW_SHOWERS_SLIGHT -> isDay ? WeatherIcons.DAY_SNOW : WeatherIcons.NIGHT_ALT_SNOW;
            case SNOW_MODERATE, SNOW_HEAVY, SNOW_GRAINS, SNOW_SHOWERS_HEAVY -> WeatherIcons.SNOW;
            case RAIN_SHOWERS_SLIGHT, RAIN_SHOWERS_MODERATE ->
                isDay ? WeatherIcons.DAY_SHOWERS : WeatherIcons.NIGHT_ALT_SHOWERS;
            case RAIN_SHOWERS_VIOLENT -> WeatherIcons.SHOWERS;
            case THUNDERSTORM -> isDay ? WeatherIcons.DAY_THUNDERSTORM : WeatherIcons.NIGHT_ALT_THUNDERSTORM;
            case THUNDERSTORM_HAIL_SLIGHT, THUNDERSTORM_HAIL_HEAVY -> WeatherIcons.HAIL;
            case UNKNOWN -> WeatherIcons.NA;
        };
    }

    public static FontIcon node(WeatherCode code, boolean isDay, int size) {
        var icon = new FontIcon(of(code, isDay));
        // AtlantaFX's stylesheet sets -fx-icon-size on every icon, overriding setIconSize(),
        // so the size goes in the inline style. Append rather than replace: Ikonli keeps
        // the icon font family in the same inline style.
        icon.setStyle(icon.getStyle() + "; -fx-icon-size: " + size + "px;");
        icon.getStyleClass().add("weather-icon");
        return icon;
    }
}
