package dev.brisa.app;

import javafx.geometry.Rectangle2D;

import java.util.List;

/// Where the main window was when Brisa last quit: its normal (not maximized)
/// bounds, and whether it was maximized on top of them.
record WindowState(double x, double y, double width, double height, boolean maximized) {

    /// How much of the window's top edge must be on a screen to count as reachable:
    /// enough of the title bar to grab and drag it back.
    private static final double GRAB_WIDTH = 120;
    private static final double GRAB_HEIGHT = 32;

    WindowState {
        if (!(width > 0 && height > 0) || !Double.isFinite(x) || !Double.isFinite(y)
            || !Double.isFinite(width) || !Double.isFinite(height)) {
            throw new IllegalArgumentException("Invalid window bounds: " + x + ", " + y + ", " + width + "x" + height);
        }
    }

    Rectangle2D bounds() {
        return new Rectangle2D(x, y, width, height);
    }

    /// False when the window would open out of reach, e.g. on a monitor that has
    /// since been unplugged.
    boolean reachableOn(List<Rectangle2D> screens) {
        var titleStrip = new Rectangle2D(x, y, width, GRAB_HEIGHT);
        for (var screen : screens) {
            double overlapX = Math.min(titleStrip.getMaxX(), screen.getMaxX()) - Math.max(titleStrip.getMinX(), screen.getMinX());
            double overlapY = Math.min(titleStrip.getMaxY(), screen.getMaxY()) - Math.max(titleStrip.getMinY(), screen.getMinY());
            if (overlapX >= Math.min(GRAB_WIDTH, width) && overlapY >= Math.min(GRAB_HEIGHT, height) / 2) {
                return true;
            }
        }
        return false;
    }
}
