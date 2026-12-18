package dev.brisa.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherCodeTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67,
                         71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99})
    void everyWmoCodeIsKnown(int code) {
        var wc = WeatherCode.of(code);
        assertEquals(code, wc.code());
        assertNotEquals(Condition.UNKNOWN, wc.condition());
    }

    @Test
    void unknownCodes() {
        assertEquals(WeatherCode.UNKNOWN, WeatherCode.of(4));
        assertEquals(WeatherCode.UNKNOWN, WeatherCode.of(-1));
    }

    @Test
    void conditionGrouping() {
        assertEquals(Condition.RAIN, WeatherCode.of(81).condition());
        assertEquals(Condition.FREEZING_RAIN, WeatherCode.of(56).condition());
        assertTrue(Condition.SNOW.isPrecipitation());
        assertFalse(Condition.FOG.isPrecipitation());
    }
}
