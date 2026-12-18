package dev.brisa.domain;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/// WMO weather interpretation codes as returned by Open-Meteo (`weather_code`).
///
/// @see <a href="https://open-meteo.com/en/docs">Open-Meteo docs, "WMO Weather interpretation codes"</a>
public enum WeatherCode {

    CLEAR_SKY(0, "Clear", Condition.CLEAR),
    MAINLY_CLEAR(1, "Mainly clear", Condition.CLEAR),
    PARTLY_CLOUDY(2, "Partly cloudy", Condition.PARTLY_CLOUDY),
    OVERCAST(3, "Overcast", Condition.CLOUDY),

    FOG(45, "Fog", Condition.FOG),
    RIME_FOG(48, "Freezing fog", Condition.FOG),

    DRIZZLE_LIGHT(51, "Light drizzle", Condition.DRIZZLE),
    DRIZZLE_MODERATE(53, "Drizzle", Condition.DRIZZLE),
    DRIZZLE_DENSE(55, "Heavy drizzle", Condition.DRIZZLE),
    FREEZING_DRIZZLE_LIGHT(56, "Light freezing drizzle", Condition.FREEZING_RAIN),
    FREEZING_DRIZZLE_DENSE(57, "Freezing drizzle", Condition.FREEZING_RAIN),

    RAIN_SLIGHT(61, "Light rain", Condition.RAIN),
    RAIN_MODERATE(63, "Rain", Condition.RAIN),
    RAIN_HEAVY(65, "Heavy rain", Condition.RAIN),
    FREEZING_RAIN_LIGHT(66, "Light freezing rain", Condition.FREEZING_RAIN),
    FREEZING_RAIN_HEAVY(67, "Freezing rain", Condition.FREEZING_RAIN),

    SNOW_SLIGHT(71, "Light snow", Condition.SNOW),
    SNOW_MODERATE(73, "Snow", Condition.SNOW),
    SNOW_HEAVY(75, "Heavy snow", Condition.SNOW),
    SNOW_GRAINS(77, "Snow grains", Condition.SNOW),

    RAIN_SHOWERS_SLIGHT(80, "Light showers", Condition.RAIN),
    RAIN_SHOWERS_MODERATE(81, "Showers", Condition.RAIN),
    RAIN_SHOWERS_VIOLENT(82, "Heavy showers", Condition.RAIN),
    SNOW_SHOWERS_SLIGHT(85, "Light snow showers", Condition.SNOW),
    SNOW_SHOWERS_HEAVY(86, "Snow showers", Condition.SNOW),

    THUNDERSTORM(95, "Thunderstorm", Condition.THUNDERSTORM),
    THUNDERSTORM_HAIL_SLIGHT(96, "Thunderstorm with hail", Condition.THUNDERSTORM),
    THUNDERSTORM_HAIL_HEAVY(99, "Thunderstorm with heavy hail", Condition.THUNDERSTORM),

    UNKNOWN(-1, "Unknown", Condition.UNKNOWN);

    private static final Map<Integer, WeatherCode> BY_CODE = Stream.of(values())
        .collect(Collectors.toUnmodifiableMap(WeatherCode::code, Function.identity()));

    private final int code;
    private final String label;
    private final Condition condition;

    WeatherCode(int code, String label, Condition condition) {
        this.code = code;
        this.label = label;
        this.condition = condition;
    }

    /// Returns the matching code, or [#UNKNOWN] for codes not defined by WMO 4677 subset.
    public static WeatherCode of(int code) {
        return BY_CODE.getOrDefault(code, UNKNOWN);
    }

    public int code() {
        return code;
    }

    /// Short English description. Localization is planned for milestone 5.
    public String label() {
        return label;
    }

    public Condition condition() {
        return condition;
    }
}
