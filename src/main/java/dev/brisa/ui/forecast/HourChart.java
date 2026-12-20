package dev.brisa.ui.forecast;

import dev.brisa.util.Messages;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.PathElement;
import javafx.scene.shape.Rectangle;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;

/// An hourly line or bar chart for one day, drawn from a [DayChartModel] with
/// themeable shapes: gridlines, axis labels, a "now" marker and a hover crosshair.
final class HourChart extends Region {

    private static final double LEFT = 60;
    private static final double RIGHT = 12;
    private static final double TOP = 28;
    private static final double BOTTOM = 26;
    private static final int LABEL_EVERY = 3;

    private final Pane plot = new Pane();
    private final Pane hover = new Pane();
    private final Line crosshair = new Line();
    private final Circle hoverDot = new Circle(4.5);
    private final Label tooltip = new Label();
    private final Label empty = new Label();

    private DayChartModel model;
    private double builtWidth = -1;
    private double builtHeight = -1;

    HourChart() {
        getStyleClass().add("hour-chart");
        setMinHeight(200);
        setPrefHeight(230);

        crosshair.getStyleClass().add("crosshair");
        hoverDot.getStyleClass().add("hover-dot");
        tooltip.getStyleClass().add("chart-tooltip");
        hover.getChildren().addAll(crosshair, hoverDot, tooltip);
        hover.setMouseTransparent(true);
        hover.setVisible(false);

        empty.getStyleClass().add("chart-empty");
        empty.setWrapText(true);

        getChildren().addAll(plot, hover, empty);
        setOnMouseMoved(this::onHover);
        setOnMouseExited(_ -> hover.setVisible(false));
    }

    void setModel(DayChartModel model) {
        this.model = model;
        builtWidth = -1;
        hover.setVisible(false);
        setAccessibleText(Messages.format("chart.accessible", model.metric().label(), model.summary()));
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        plot.resizeRelocate(0, 0, w, h);
        hover.resizeRelocate(0, 0, w, h);
        empty.resizeRelocate(LEFT, 0, Math.max(0, w - LEFT - RIGHT), h);
        if (model != null && (w != builtWidth || h != builtHeight)) {
            builtWidth = w;
            builtHeight = h;
            rebuild(w, h);
        }
    }

    // ---- geometry -------------------------------------------------------------

    private double plotWidth() { return builtWidth - LEFT - RIGHT; }
    private double plotHeight() { return builtHeight - TOP - BOTTOM; }

    private double slot() {
        return plotWidth() / Math.max(1, model.hours().size());
    }

    private double x(int index) {
        return LEFT + (index + 0.5) * slot();
    }

    private double y(double value) {
        double span = model.max() - model.min();
        double t = span > 0 ? (value - model.min()) / span : 0;
        return TOP + (1 - Math.clamp(t, 0, 1)) * plotHeight();
    }

    // ---- drawing -----------------------------------------------------------------

    private void rebuild(double w, double h) {
        plot.getChildren().clear();
        boolean noData = model.isEmpty();
        empty.setVisible(noData);
        empty.setText(noData ? model.summary() : "");
        if (noData || plotWidth() <= 0 || plotHeight() <= 0) {
            return;
        }

        for (double tick : model.ticks()) {
            double ty = y(tick);
            var grid = new Line(LEFT, ty, w - RIGHT, ty);
            grid.getStyleClass().add("grid-line");
            var label = new Label(model.axisFormat().apply(tick));
            label.getStyleClass().add("axis-label");
            label.setLayoutX(4);
            label.setLayoutY(ty - 9);
            label.setPrefWidth(LEFT - 10);
            label.setAlignment(Pos.CENTER_RIGHT);
            plot.getChildren().addAll(grid, label);
        }

        var hours = model.hours();
        for (int i = 0; i < hours.size(); i += LABEL_EVERY) {
            var label = new Label(tooltipHour(i));
            label.getStyleClass().add("axis-label");
            label.setLayoutX(x(i) - 24);
            label.setPrefWidth(48);
            label.setAlignment(Pos.CENTER);
            label.setLayoutY(h - BOTTOM + 6);
            plot.getChildren().add(label);
        }

        if (model.nowIndex() >= 0) {
            double nx = x(model.nowIndex());
            var now = new Line(nx, TOP - 6, nx, h - BOTTOM);
            now.getStyleClass().add("now-line");
            var nowLabel = new Label(Messages.get("forecast.now"));
            nowLabel.getStyleClass().add("now-label");
            nowLabel.setLayoutX(nx + 4);
            nowLabel.setLayoutY(TOP - 22);
            plot.getChildren().addAll(now, nowLabel);
        }

        if (model.kind() == DayChartModel.Kind.BARS) {
            drawBars();
        } else {
            if (model.secondary() != null) {
                var dashed = new Path(Splines.through(points(model.secondary())));
                dashed.getStyleClass().add("secondary-line");
                plot.getChildren().add(dashed);
            }
            var pts = points(model.primary());
            if (pts.size() > 1) {
                var area = new Path(area(pts, y(model.min())));
                area.getStyleClass().add("chart-area");
                var line = new Path(Splines.through(pts));
                line.getStyleClass().add("chart-line");
                plot.getChildren().addAll(area, line);
            }
        }

        if (model.directions() != null) {
            for (int i = 0; i < hours.size(); i += LABEL_EVERY) {
                double bearing = model.directions()[i];
                if (Double.isNaN(bearing)) {
                    continue;
                }
                var arrow = new FontIcon(Feather.ARROW_UP);
                arrow.getStyleClass().add("wind-arrow-small");
                arrow.setRotate(bearing + 180); // points where the wind blows to
                arrow.setLayoutX(x(i) - 7);
                arrow.setLayoutY(TOP - 8);
                plot.getChildren().add(arrow);
            }
        }
    }

    private void drawBars() {
        double barWidth = Math.max(3, slot() * 0.62);
        double base = y(model.min());
        for (int i = 0; i < model.primary().length; i++) {
            double v = model.primary()[i];
            if (Double.isNaN(v)) {
                continue;
            }
            double top = y(v);
            var bar = new Rectangle(x(i) - barWidth / 2, top, barWidth, Math.max(1.5, base - top));
            bar.setArcWidth(Math.min(6, barWidth));
            bar.setArcHeight(Math.min(6, barWidth));
            bar.getStyleClass().add("bar");
            if (model.barClasses() != null) {
                bar.getStyleClass().add(model.barClasses()[i]);
            }
            plot.getChildren().add(bar);
        }
    }

    private List<Point2D> points(double[] values) {
        var pts = new ArrayList<Point2D>();
        for (int i = 0; i < values.length; i++) {
            if (!Double.isNaN(values[i])) {
                pts.add(new Point2D(x(i), y(values[i])));
            }
        }
        return pts;
    }

    private static List<PathElement> area(List<Point2D> pts, double baseline) {
        var elements = Splines.through(pts);
        elements.add(new LineTo(pts.getLast().getX(), baseline));
        elements.add(new LineTo(pts.getFirst().getX(), baseline));
        elements.add(new ClosePath());
        return elements;
    }

    /// The hour part of the tooltip ("2 PM  ·  …"), reused for axis labels so both match.
    private String tooltipHour(int index) {
        String tip = model.tooltips().get(index);
        int sep = tip.indexOf("  ·  ");
        return sep < 0 ? tip : tip.substring(0, sep);
    }

    // ---- hover --------------------------------------------------------------------

    private void onHover(MouseEvent e) {
        if (model == null || model.isEmpty() || plotWidth() <= 0) {
            hover.setVisible(false);
            return;
        }
        int index = (int) Math.floor((e.getX() - LEFT) / slot());
        if (index < 0 || index >= model.hours().size() || e.getY() < TOP - 10 || e.getY() > builtHeight - BOTTOM) {
            hover.setVisible(false);
            return;
        }
        double cx = x(index);
        crosshair.setStartX(cx);
        crosshair.setEndX(cx);
        crosshair.setStartY(TOP);
        crosshair.setEndY(builtHeight - BOTTOM);

        double v = model.primary()[index];
        hoverDot.setVisible(!Double.isNaN(v) && model.kind() == DayChartModel.Kind.LINE);
        if (!Double.isNaN(v)) {
            hoverDot.setCenterX(cx);
            hoverDot.setCenterY(y(v));
        }

        tooltip.setText(model.tooltips().get(index));
        tooltip.applyCss();
        double tw = tooltip.prefWidth(-1);
        tooltip.setLayoutX(Math.clamp(cx - tw / 2, LEFT, Math.max(LEFT, builtWidth - RIGHT - tw)));
        tooltip.setLayoutY(2);
        hover.setVisible(true);
    }
}
