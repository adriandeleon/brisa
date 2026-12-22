package dev.brisa.ui.forecast;

import dev.brisa.domain.HourlyForecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.ui.TemperatureLabel;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import dev.brisa.util.Messages;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.PathElement;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/// GNOME-style hourly forecast: a horizontally scrolling strip with a smooth
/// temperature curve, per-hour icons and precipitation chances.
///
/// Built from scene-graph shapes rather than a Canvas so colors come from the
/// active AtlantaFX theme via CSS.
final class HourlyStrip extends ScrollPane {

    static final int HOURS = 25;

    private static final double COLUMN = 60;
    private static final double HEIGHT = 178;
    private static final double HOUR_Y = 6;
    private static final double ICON_Y = 30;
    private static final double CURVE_TOP = 90;
    private static final double CURVE_BOTTOM = 130;
    private static final double PRECIP_Y = 152;
    private static final int PRECIP_THRESHOLD = 10;

    private final Pane canvas = new Pane();

    HourlyStrip() {
        getStyleClass().add("hourly-strip");
        canvas.getStyleClass().add("hourly-canvas");
        canvas.setPrefHeight(HEIGHT);
        canvas.setMinHeight(HEIGHT);
        setContent(canvas);
        setFitToHeight(true);
        setVbarPolicy(ScrollBarPolicy.NEVER);
        setHbarPolicy(ScrollBarPolicy.AS_NEEDED);
        setPannable(true);
        setFocusTraversable(true);
        setAccessibleText(Messages.get("hourly.accessible"));
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            double step = COLUMN * 3 / Math.max(1, canvas.getWidth() - getViewportBounds().getWidth());
            switch (e.getCode()) {
                case LEFT -> setHvalue(Math.max(0, getHvalue() - step));
                case RIGHT -> setHvalue(Math.min(1, getHvalue() + step));
                case HOME -> setHvalue(0);
                case END -> setHvalue(1);
                default -> { return; }
            }
            e.consume();
        });
    }

    void update(List<HourlyForecast> hours, LocalDateTime now, UnitFormatter units, TimeFormats times) {
        canvas.getChildren().clear();
        canvas.setPrefWidth(hours.size() * COLUMN);
        if (hours.isEmpty()) {
            return;
        }

        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (var h : hours) {
            if (!Double.isNaN(h.temperature())) {
                min = Math.min(min, h.temperature());
                max = Math.max(max, h.temperature());
            }
        }
        double span = Math.max(max - min, 1.0);

        var points = new ArrayList<Point2D>();
        var nodes = new ArrayList<Node>();
        for (int i = 0; i < hours.size(); i++) {
            var h = hours.get(i);
            double cx = i * COLUMN + COLUMN / 2;

            boolean isNow = i == 0 && h.time().getHour() == now.getHour();
            var hourLabel = label(isNow ? Messages.get("forecast.now") : times.hour(h.time()), "hour-label", isNow ? "now" : null);
            hourLabel.setAccessibleText(h.precipitationProbability() >= PRECIP_THRESHOLD
                ? Messages.format("hourly.hour.accessiblePrecip", hourLabel.getText(), h.code().label(),
                    units.temperatures(h.temperature()), units.percent(h.precipitationProbability()))
                : Messages.format("hourly.hour.accessible", hourLabel.getText(), h.code().label(),
                    units.temperatures(h.temperature())));
            nodes.add(centered(hourLabel, cx, HOUR_Y));

            var icon = WeatherIcon.node(h.code(), h.isDay(), 22);
            icon.setLayoutX(cx - 11);
            icon.setLayoutY(ICON_Y + 22);
            nodes.add(icon);

            if (!Double.isNaN(h.temperature())) {
                double y = CURVE_BOTTOM - (h.temperature() - min) / span * (CURVE_BOTTOM - CURVE_TOP);
                points.add(new Point2D(cx, y));
                var temp = new TemperatureLabel("temp-label", Pos.BASELINE_CENTER);
                temp.set(units, h.temperature());
                temp.setMinWidth(COLUMN);
                temp.setPrefWidth(COLUMN);
                temp.setMaxWidth(COLUMN);
                temp.setLayoutX(cx - COLUMN / 2);
                temp.setLayoutY(y - 26);
                nodes.add(temp);
            }

            if (h.precipitationProbability() >= PRECIP_THRESHOLD) {
                nodes.add(centered(label(units.percent(h.precipitationProbability()), "precip-label", null),
                    cx, PRECIP_Y));
            }
        }

        if (points.size() > 1) {
            var area = new Path(areaElements(points));
            area.getStyleClass().add("temp-area");
            var line = new Path(Splines.through(points));
            line.getStyleClass().add("temp-line");
            canvas.getChildren().addAll(area, line);
        }
        canvas.getChildren().addAll(nodes);
    }

    /// Scrolls back to the first hour. Called when the place changes; refreshes and
    /// setting changes keep the user's scroll position.
    void scrollToStart() {
        setHvalue(0);
    }

    private static Label label(String text, String styleClass, String extraClass) {
        var label = new Label(text);
        label.getStyleClass().add(styleClass);
        if (extraClass != null) {
            label.getStyleClass().add(extraClass);
        }
        label.setMinWidth(COLUMN);
        label.setPrefWidth(COLUMN);
        label.setMaxWidth(COLUMN);
        return label;
    }

    private static Label centered(Label label, double cx, double y) {
        label.setLayoutX(cx - COLUMN / 2);
        label.setLayoutY(y);
        return label;
    }

    private static List<PathElement> areaElements(List<Point2D> p) {
        var elements = Splines.through(p);
        elements.add(new LineTo(p.getLast().getX(), HEIGHT - 34));
        elements.add(new LineTo(p.getFirst().getX(), HEIGHT - 34));
        elements.add(new ClosePath());
        return elements;
    }
}
