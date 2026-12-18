package dev.brisa.ui.forecast;

import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;

import java.util.ArrayList;

/// Maps temperatures (°C) to colors for range bars, macOS-style: violet when
/// freezing, through blue, teal, green and yellow, to red when hot.
final class TemperatureColors {

    private static final double[] TEMPS = {-20, 0, 10, 18, 24, 30, 38};
    private static final Color[] COLORS = {
        Color.web("#7b6cf6"), Color.web("#3d8bfd"), Color.web("#2ec4b6"), Color.web("#8bd346"),
        Color.web("#ffd43b"), Color.web("#ff922b"), Color.web("#f03e3e"),
    };

    private TemperatureColors() {}

    static Color of(double celsius) {
        if (celsius <= TEMPS[0]) {
            return COLORS[0];
        }
        for (int i = 1; i < TEMPS.length; i++) {
            if (celsius <= TEMPS[i]) {
                double t = (celsius - TEMPS[i - 1]) / (TEMPS[i] - TEMPS[i - 1]);
                return COLORS[i - 1].interpolate(COLORS[i], t);
            }
        }
        return COLORS[COLORS.length - 1];
    }

    /// Horizontal gradient from `min` to `max`, with a stop at every palette
    /// temperature inside the range so long bars pass through all their colors.
    static Paint gradient(double min, double max) {
        if (!(max > min)) {
            return of(min);
        }
        var stops = new ArrayList<Stop>();
        stops.add(new Stop(0, of(min)));
        for (double t : TEMPS) {
            if (t > min && t < max) {
                stops.add(new Stop((t - min) / (max - min), of(t)));
            }
        }
        stops.add(new Stop(1, of(max)));
        return new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, stops);
    }
}
