package dev.brisa.ui.forecast;

import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;

/// Two children side by side when wide enough, stacked otherwise.
final class ResponsiveRow extends GridPane {

    private final Node first;
    private final Node second;
    private final double breakpoint;
    private final double firstPercent;
    private Boolean wide;

    ResponsiveRow(Node first, Node second, double breakpoint, double firstPercent) {
        this.first = first;
        this.second = second;
        this.breakpoint = breakpoint;
        this.firstPercent = firstPercent;
        getStyleClass().add("responsive-row");
        arrange(true);
        widthProperty().addListener((_, _, w) -> {
            if (w.doubleValue() > 0) {
                arrange(w.doubleValue() >= breakpoint);
            }
        });
    }

    private void arrange(boolean wideLayout) {
        if (Boolean.valueOf(wideLayout).equals(wide)) {
            return;
        }
        wide = wideLayout;
        getChildren().clear();
        getColumnConstraints().clear();
        if (wideLayout) {
            getColumnConstraints().addAll(percent(firstPercent), percent(100 - firstPercent));
            add(first, 0, 0);
            add(second, 1, 0);
        } else {
            getColumnConstraints().add(percent(100));
            add(first, 0, 0);
            add(second, 0, 1);
        }
        GridPane.setValignment(first, VPos.TOP);
        GridPane.setValignment(second, VPos.TOP);
    }

    private static ColumnConstraints percent(double value) {
        var c = new ColumnConstraints();
        c.setPercentWidth(value);
        return c;
    }
}
