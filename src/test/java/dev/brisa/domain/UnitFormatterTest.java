package dev.brisa.domain;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnitFormatterTest {

    private final UnitFormatter metric = new UnitFormatter(UnitSystem.METRIC, Locale.US);
    private final UnitFormatter imperial = new UnitFormatter(UnitSystem.IMPERIAL, Locale.US);

    @Test
    void temperature() {
        assertEquals("21°", metric.temperature(21.4));
        assertEquals("71°", imperial.temperature(21.4)); // 70.52 °F
        assertEquals("0°", metric.temperature(-0.4), "no negative zero");
        assertEquals("-40°", imperial.temperature(-40));
    }

    @Test
    void temperatureScaleIsIndependentOfUnits() {
        var fahrenheitMetric = new UnitFormatter(UnitSystem.METRIC, TemperatureUnit.FAHRENHEIT, null, Locale.US);
        assertEquals("71°", fahrenheitMetric.temperature(21.4));
        assertEquals("15 km/h", fahrenheitMetric.speed(14.6));
        assertEquals("", fahrenheitMetric.secondaryTemperature(21.4));
        assertEquals("71°", fahrenheitMetric.temperatures(21.4));
    }

    @Test
    void bothScales() {
        var celsiusFirst = UnitFormatter.of(UnitSystem.METRIC, TemperatureMode.BOTH, TemperatureUnit.CELSIUS, Locale.US);
        assertEquals("21°", celsiusFirst.temperature(21.4));
        assertEquals("71°F", celsiusFirst.secondaryTemperature(21.4));
        assertEquals("21° (71°F)", celsiusFirst.temperatures(21.4));
        assertEquals(21.4, celsiusFirst.temperatureValue(21.4), 1e-9);

        var fahrenheitFirst = UnitFormatter.of(UnitSystem.METRIC, TemperatureMode.BOTH, TemperatureUnit.FAHRENHEIT,
            Locale.US);
        assertEquals("71° (21°C)", fahrenheitFirst.temperatures(21.4));
        assertEquals(70.52, fahrenheitFirst.temperatureValue(21.4), 1e-9);

        assertEquals("", celsiusFirst.secondaryTemperature(Double.NaN), "nothing beside a missing value");
        assertEquals(UnitFormatter.MISSING, celsiusFirst.temperatures(Double.NaN));
    }

    @Test
    void singleModeIgnoresThePreferredPrimary() {
        var celsius = UnitFormatter.of(UnitSystem.IMPERIAL, TemperatureMode.CELSIUS, TemperatureUnit.FAHRENHEIT,
            Locale.US);
        assertEquals(TemperatureUnit.CELSIUS, celsius.temperatureUnit());
        assertEquals("21°", celsius.temperatures(21.4));
    }

    @Test
    void windPrecipitationPressureDistance() {
        assertEquals("15 km/h", metric.speed(14.6));
        assertEquals("9 mph", imperial.speed(14.6));
        assertEquals("3.9 mm", metric.precipitation(3.9));
        assertEquals("0.15 in", imperial.precipitation(3.9));
        assertEquals("1,014 hPa", metric.pressure(1013.7));
        assertEquals("29.93 inHg", imperial.pressure(1013.7));
        assertEquals("22 km", metric.distance(21620));
        assertEquals("8.5 km", metric.distance(8500));
        assertEquals("13 mi", imperial.distance(21620));
        assertEquals("88%", metric.percent(88));
    }

    @Test
    void localeAffectsSeparators() {
        var german = new UnitFormatter(UnitSystem.METRIC, Locale.GERMANY);
        assertEquals("3,9 mm", german.precipitation(3.9));
    }

    @Test
    void missingValues() {
        assertEquals(UnitFormatter.MISSING, metric.temperature(Double.NaN));
        assertEquals(UnitFormatter.MISSING, imperial.pressure(Double.NaN));
    }

    @Test
    void defaultsByLocale() {
        assertEquals(UnitSystem.IMPERIAL, UnitSystem.forLocale(Locale.US));
        assertEquals(UnitSystem.METRIC, UnitSystem.forLocale(Locale.UK));
        assertEquals(UnitSystem.METRIC, UnitSystem.forLocale(Locale.of("es", "ES")));
    }

    @Test
    void compass() {
        assertEquals("N", Compass.point(0));
        assertEquals("N", Compass.point(359));
        assertEquals("SW", Compass.point(220));
        assertEquals("W", Compass.point(-90));
        assertEquals("", Compass.point(Double.NaN));
    }

    @Test
    void aqiCategories() {
        assertEquals(AqiCategory.GOOD, AqiCategory.ofUsAqi(50.4));
        assertEquals(AqiCategory.MODERATE, AqiCategory.ofUsAqi(51));
        assertEquals(AqiCategory.HAZARDOUS, AqiCategory.ofUsAqi(450));
        assertEquals(AqiCategory.UNKNOWN, AqiCategory.ofUsAqi(Double.NaN));
    }
}
