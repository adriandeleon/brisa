package dev.brisa.ui.shell;

import atlantafx.base.theme.Styles;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/// Skeleton of the forecast screen so the overall layout can be judged early.
/// Each section is replaced by a real view in milestone 3.
final class ForecastPlaceholder extends ScrollPane {

    ForecastPlaceholder() {
        getStyleClass().add("forecast-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        var hero = new VBox(
            styled(new Label("--°"), "hero-temp"),
            styled(new Label("Add a place to see the weather"), "hero-condition")
        );
        hero.getStyleClass().add("hero");

        var hourly = section("Hourly forecast", 140);

        var daily = section("10-day forecast", 320);
        var tiles = section("Conditions", 320);
        HBox.setHgrow(daily, Priority.ALWAYS);
        HBox.setHgrow(tiles, Priority.ALWAYS);
        var row = new HBox(daily, tiles);
        row.getStyleClass().add("section-row");

        var content = new VBox(hero, hourly, row);
        content.getStyleClass().add("forecast-content");
        setContent(content);
    }

    private static VBox section(String title, double minHeight) {
        var heading = new Label(title.toUpperCase());
        heading.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED, "section-title");
        var box = new VBox(heading);
        box.getStyleClass().add("section");
        box.setMinHeight(minHeight);
        return box;
    }

    private static <T extends Node> T styled(T node, String styleClass) {
        node.getStyleClass().add(styleClass);
        return node;
    }
}
