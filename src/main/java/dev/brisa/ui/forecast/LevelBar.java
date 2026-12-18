package dev.brisa.ui.forecast;

import javafx.scene.layout.Region;

/// A colored scale (styled via CSS, e.g. `uv` or `aqi`) with a marker at a fraction 0–1.
final class LevelBar extends Region {

    private static final double HEIGHT = 6;
    private static final double DOT = 10;

    private final Region track = new Region();
    private final Region marker = new Region();
    private double fraction;

    LevelBar(String scaleClass, double fraction) {
        getStyleClass().addAll("level-bar", scaleClass);
        track.getStyleClass().add("track");
        marker.getStyleClass().add("marker");
        getChildren().addAll(track, marker);
        this.fraction = Double.isNaN(fraction) ? 0 : Math.clamp(fraction, 0, 1);
        marker.setVisible(!Double.isNaN(fraction));
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        track.resizeRelocate(0, (h - HEIGHT) / 2, w, HEIGHT);
        double x = DOT / 2 + fraction * (w - DOT);
        marker.resizeRelocate(x - DOT / 2, (h - DOT) / 2, DOT, DOT);
    }

    @Override
    protected double computePrefHeight(double width) {
        return DOT + 2;
    }

    @Override
    protected double computePrefWidth(double height) {
        return 100;
    }
}
