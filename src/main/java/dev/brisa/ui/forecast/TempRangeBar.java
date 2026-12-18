package dev.brisa.ui.forecast;

import javafx.geometry.Insets;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;

/// A day's low–high range drawn on a shared week-wide scale, filled with a
/// temperature gradient, with an optional marker for the current temperature.
final class TempRangeBar extends Region {

    private static final double BAR_HEIGHT = 6;
    private static final double DOT = 10;

    private final Region track = new Region();
    private final Region fill = new Region();
    private final Region dot = new Region();

    private double scaleMin;
    private double scaleMax;
    private double low;
    private double high;
    private double current = Double.NaN;

    TempRangeBar() {
        getStyleClass().add("temp-range-bar");
        track.getStyleClass().add("track");
        fill.getStyleClass().add("fill");
        dot.getStyleClass().add("current-dot");
        dot.setVisible(false);
        getChildren().addAll(track, fill, dot);
        setMinWidth(60);
        setPrefWidth(160);
    }

    void set(double scaleMin, double scaleMax, double low, double high, double current) {
        this.scaleMin = scaleMin;
        this.scaleMax = scaleMax;
        this.low = low;
        this.high = high;
        this.current = current;
        fill.setBackground(new Background(new BackgroundFill(
            TemperatureColors.gradient(low, high), new CornerRadii(BAR_HEIGHT / 2), Insets.EMPTY)));
        dot.setVisible(!Double.isNaN(current));
        requestLayout();
    }

    private double x(double celsius, double width) {
        double span = scaleMax - scaleMin;
        double fraction = span > 0 ? (celsius - scaleMin) / span : 0;
        return Math.clamp(fraction, 0, 1) * width;
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth() - snappedLeftInset() - snappedRightInset();
        double y = (getHeight() - BAR_HEIGHT) / 2;
        double left = snappedLeftInset();
        track.resizeRelocate(left, y, w, BAR_HEIGHT);
        if (Double.isNaN(low) || Double.isNaN(high)) {
            fill.resizeRelocate(left, y, 0, BAR_HEIGHT);
        } else {
            double x0 = Math.min(x(low, w), Math.max(w - BAR_HEIGHT, 0));
            double x1 = Math.max(x(high, w), x0 + BAR_HEIGHT);
            fill.resizeRelocate(left + x0, y, x1 - x0, BAR_HEIGHT);
        }
        if (dot.isVisible()) {
            dot.resizeRelocate(left + x(current, w) - DOT / 2, (getHeight() - DOT) / 2, DOT, DOT);
        }
    }

    @Override
    protected double computePrefHeight(double width) {
        return DOT + 4;
    }
}
