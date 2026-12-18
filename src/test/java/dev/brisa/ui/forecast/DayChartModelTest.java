package dev.brisa.ui.forecast;

import dev.brisa.data.AirQualityClient;
import dev.brisa.data.Fixtures;
import dev.brisa.data.OpenMeteoClient;
import dev.brisa.domain.AirQuality;
import dev.brisa.domain.AqiCategory;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.TimeFormats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DayChartModelTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);   // fixture "now": 01:45
    private static final LocalDate LAST_DAY = LocalDate.of(2026, 12, 27);

    private final UnitFormatter metric = new UnitFormatter(UnitSystem.METRIC, Locale.US);
    private final UnitFormatter imperial = new UnitFormatter(UnitSystem.IMPERIAL, Locale.US);
    private final TimeFormats times = new TimeFormats(Locale.US, HourCycle.H24);

    private Forecast forecast;
    private Optional<AirQuality> air;

    @BeforeEach
    void setUp() throws Exception {
        forecast = OpenMeteoClient.parse(Fixtures.read("forecast-madrid.json"), Fixtures.MADRID);
        air = Optional.of(AirQualityClient.parse(Fixtures.read("air-quality-madrid.json")));
    }

    private DayChartModel build(DayMetric metric, LocalDate date, UnitFormatter units) {
        return DayChartModel.build(metric, forecast, air, date, units, times);
    }

    @ParameterizedTest
    @EnumSource(DayMetric.class)
    void everyMetricIsConsistentForToday(DayMetric m) {
        var model = build(m, TODAY, metric);

        assertEquals(24, model.hours().size());
        assertEquals(24, model.primary().length);
        assertEquals(24, model.tooltips().size());
        assertFalse(model.summary().isBlank());
        assertEquals(1, model.nowIndex(), "01:45 falls in the 01:00 slot");
        for (double v : model.primary()) {
            assertTrue(Double.isNaN(v) || (v >= model.min() && v <= model.max()), m + " value " + v + " outside axis");
        }
    }

    @Test
    void temperatureIsConvertedToDisplayUnits() {
        var c = build(DayMetric.TEMPERATURE, TODAY, metric);
        var f = build(DayMetric.TEMPERATURE, TODAY, imperial);

        assertEquals(c.primary()[0] * 9 / 5 + 32, f.primary()[0], 1e-9);
        assertEquals(24, c.secondary().length, "feels-like is drawn as a second line");
        assertTrue(c.summary().startsWith("High 11°, low 6°."), c.summary());
        assertTrue(f.summary().startsWith("High 52°, low 43°."), f.summary());
    }

    @Test
    void futureDaysHaveNoNowMarker() {
        assertEquals(-1, build(DayMetric.HUMIDITY, LAST_DAY, metric).nowIndex());
    }

    @Test
    void airQualityIsMissingBeyondItsFiveDayRange() {
        var model = build(DayMetric.AIR_QUALITY, LAST_DAY, metric);

        assertTrue(model.isEmpty());
        assertTrue(model.summary().contains("isn't available"));
    }

    @Test
    void airQualityBarsAreColoredByCategory() {
        var model = build(DayMetric.AIR_QUALITY, TODAY, metric);

        for (int i = 0; i < model.primary().length; i++) {
            double v = model.primary()[i];
            assertEquals(DayChartModel.aqiClass(AqiCategory.ofUsAqi(v)), model.barClasses()[i]);
        }
        assertTrue(model.max() >= 100, "AQI axis always shows the Good/Moderate boundary");
    }

    @Test
    void windCarriesDirectionsAndStartsAtZero() {
        var model = build(DayMetric.WIND, TODAY, metric);

        assertEquals(0, model.min());
        assertEquals(24, model.directions().length);
        assertTrue(model.summary().contains("gusts"));
        assertNull(model.secondary());
    }

    @Test
    void uvLevels() {
        assertEquals("level-1", DayChartModel.uvClass(2.4));
        assertEquals("level-2", DayChartModel.uvClass(3));
        assertEquals("level-5", DayChartModel.uvClass(11));
        assertEquals("level-none", DayChartModel.uvClass(Double.NaN));
    }

    @Test
    void niceTicks() {
        assertArrayEquals(new double[]{0, 25, 50, 75, 100}, DayChartModel.niceTicks(0, 98, 4));
        assertArrayEquals(new double[]{4, 6, 8, 10, 12}, DayChartModel.niceTicks(5.1, 11.2, 4));
        assertArrayEquals(new double[]{-10, -5, 0, 5}, DayChartModel.niceTicks(-7, 3, 4));
        var flat = DayChartModel.niceTicks(20, 20, 4);
        assertTrue(flat[0] < 20 && flat[flat.length - 1] > 20, Arrays.toString(flat));
    }

    @Test
    void selectedDayIsKeptOnlyForTheSamePlace() {
        var tomorrow = TODAY.plusDays(1);

        assertEquals(tomorrow, ForecastViewModel.dayToShow(tomorrow, forecast, true));
        assertEquals(TODAY, ForecastViewModel.dayToShow(tomorrow, forecast, false), "new place starts on today");
        assertEquals(TODAY, ForecastViewModel.dayToShow(TODAY.minusDays(1), forecast, true), "past days aren't shown");
        assertEquals(TODAY, ForecastViewModel.dayToShow(LAST_DAY.plusDays(5), forecast, true));
        assertEquals(TODAY, ForecastViewModel.dayToShow(null, forecast, true));
    }
}
