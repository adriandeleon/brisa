package dev.brisa.ui.forecast;

import javafx.geometry.Point2D;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.PathElement;

import java.util.ArrayList;
import java.util.List;

/// Smooth curves for charts.
final class Splines {

    private Splines() {}

    /// A Catmull-Rom spline through every point, expressed as cubic Béziers.
    static List<PathElement> through(List<Point2D> p) {
        var elements = new ArrayList<PathElement>();
        elements.add(new MoveTo(p.getFirst().getX(), p.getFirst().getY()));
        for (int i = 0; i < p.size() - 1; i++) {
            Point2D p0 = p.get(Math.max(i - 1, 0));
            Point2D p1 = p.get(i);
            Point2D p2 = p.get(i + 1);
            Point2D p3 = p.get(Math.min(i + 2, p.size() - 1));
            elements.add(new CubicCurveTo(
                p1.getX() + (p2.getX() - p0.getX()) / 6, p1.getY() + (p2.getY() - p0.getY()) / 6,
                p2.getX() - (p3.getX() - p1.getX()) / 6, p2.getY() - (p3.getY() - p1.getY()) / 6,
                p2.getX(), p2.getY()));
        }
        return elements;
    }
}
