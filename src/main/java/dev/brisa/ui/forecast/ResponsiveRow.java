package dev.brisa.ui.forecast;

import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;

/// Two children side by side when wide enough, stacked otherwise. When the second is not
/// managed (hidden from the layout), the first takes the whole width.
final class ResponsiveRow extends GridPane {

    private final Node first;
    private final Node second;
    private final double breakpoint;
    private final double firstPercent;
    private boolean wide = true;
    private String arranged;

    ResponsiveRow(Node first, Node second, double breakpoint, double firstPercent) {
        this.first = first;
        this.second = second;
        this.breakpoint = breakpoint;
        this.firstPercent = firstPercent;
        getStyleClass().add("responsive-row");
        arrange();
        widthProperty().addListener((_, _, w) -> {
            if (w.doubleValue() > 0) {
                wide = w.doubleValue() >= breakpoint;
                arrange();
            }
        });
        second.managedProperty().addListener((_, _, _) -> arrange());
    }

    private void arrange() {
        boolean twoColumns = wide && second.isManaged();
        String layout = twoColumns ? "two" : "one";
        if (layout.equals(arranged)) {
            return;
        }
        arranged = layout;
        getChildren().clear();
        getColumnConstraints().clear();
        if (twoColumns) {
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
