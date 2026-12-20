package dev.brisa.domain;

import dev.brisa.util.Messages;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/// WMO weather interpretation codes as returned by Open-Meteo (`weather_code`).
///
/// @see <a href="https://open-meteo.com/en/docs">Open-Meteo docs, "WMO Weather interpretation codes"</a>
public enum WeatherCode {

    CLEAR_SKY(0, Condition.CLEAR),
    MAINLY_CLEAR(1, Condition.CLEAR),
    PARTLY_CLOUDY(2, Condition.PARTLY_CLOUDY),
    OVERCAST(3, Condition.CLOUDY),

    FOG(45, Condition.FOG),
    RIME_FOG(48, Condition.FOG),

    DRIZZLE_LIGHT(51, Condition.DRIZZLE),
    DRIZZLE_MODERATE(53, Condition.DRIZZLE),
    DRIZZLE_DENSE(55, Condition.DRIZZLE),
    FREEZING_DRIZZLE_LIGHT(56, Condition.FREEZING_RAIN),
    FREEZING_DRIZZLE_DENSE(57, Condition.FREEZING_RAIN),

    RAIN_SLIGHT(61, Condition.RAIN),
    RAIN_MODERATE(63, Condition.RAIN),
    RAIN_HEAVY(65, Condition.RAIN),
    FREEZING_RAIN_LIGHT(66, Condition.FREEZING_RAIN),
    FREEZING_RAIN_HEAVY(67, Condition.FREEZING_RAIN),

    SNOW_SLIGHT(71, Condition.SNOW),
    SNOW_MODERATE(73, Condition.SNOW),
    SNOW_HEAVY(75, Condition.SNOW),
    SNOW_GRAINS(77, Condition.SNOW),

    RAIN_SHOWERS_SLIGHT(80, Condition.RAIN),
    RAIN_SHOWERS_MODERATE(81, Condition.RAIN),
    RAIN_SHOWERS_VIOLENT(82, Condition.RAIN),
    SNOW_SHOWERS_SLIGHT(85, Condition.SNOW),
    SNOW_SHOWERS_HEAVY(86, Condition.SNOW),

    THUNDERSTORM(95, Condition.THUNDERSTORM),
    THUNDERSTORM_HAIL_SLIGHT(96, Condition.THUNDERSTORM),
    THUNDERSTORM_HAIL_HEAVY(99, Condition.THUNDERSTORM),

    UNKNOWN(-1, Condition.UNKNOWN);

    private static final Map<Integer, WeatherCode> BY_CODE = Stream.of(values())
        .collect(Collectors.toUnmodifiableMap(WeatherCode::code, Function.identity()));

    private final int code;
    private final Condition condition;

    WeatherCode(int code, Condition condition) {
        this.code = code;
        this.condition = condition;
    }

    /// Returns the matching code, or [#UNKNOWN] for codes not defined by WMO 4677 subset.
    public static WeatherCode of(int code) {
        return BY_CODE.getOrDefault(code, UNKNOWN);
    }

    public int code() {
        return code;
    }

    /// Short description in the display language.
    public String label() {
        return Messages.get("weather.code." + (this == UNKNOWN ? "unknown" : Integer.toString(code)));
    }

    public Condition condition() {
        return condition;
    }
}
