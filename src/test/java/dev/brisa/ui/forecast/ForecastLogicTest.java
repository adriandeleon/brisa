package dev.brisa.ui.forecast;

import dev.brisa.data.WeatherApiException;
import dev.brisa.domain.Condition;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.MoveTo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ForecastLogicTest {

    @Test
    void temperatureColorsClampAndInterpolate() {
        assertEquals(Color.web("#7b6cf6"), TemperatureColors.of(-40));
        assertEquals(Color.web("#f03e3e"), TemperatureColors.of(50));
        assertEquals(Color.web("#3d8bfd"), TemperatureColors.of(0));
        assertInstanceOf(Color.class, TemperatureColors.gradient(10, 10), "flat range is a solid color");
        var gradient = assertInstanceOf(LinearGradient.class, TemperatureColors.gradient(-5, 25));
        // -5, then palette stops at 0, 10, 18, 24, then 25
        assertEquals(6, gradient.getStops().size());
    }

    @Test
    void errorMessagesAreFriendly() {
        assertEquals("You appear to be offline.",
            ForecastViewModel.describe(new CompletionException(new UnknownHostException("api.open-meteo.com"))));
        assertEquals("You appear to be offline.", ForecastViewModel.describe(new ConnectException()));
        assertEquals("Weather service error: down",
            ForecastViewModel.describe(new CompletionException(new WeatherApiException("Weather service error: down"))));
        assertFalse(ForecastViewModel.describe(new IllegalStateException()).isBlank());
    }

    @ParameterizedTest
    @EnumSource(Condition.class)
    void everyConditionHasASky(Condition condition) {
        assertFalse(HeroPane.skyName(condition).isBlank());
    }

    @Test
    void curvePassesThroughEveryPoint() {
        var points = List.of(new Point2D(0, 10), new Point2D(60, 20), new Point2D(120, 5));
        var elements = Splines.through(points);

        assertEquals(3, elements.size());
        var start = assertInstanceOf(MoveTo.class, elements.getFirst());
        assertEquals(10, start.getY());
        var last = assertInstanceOf(CubicCurveTo.class, elements.getLast());
        assertEquals(120, last.getX());
        assertEquals(5, last.getY());
    }
}
