package dev.brisa.ui.shell;

import atlantafx.base.controls.CustomTextField;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/// Saved-locations sidebar (macOS-style list of city cards).
/// Search and the location list are wired up in milestone 4.
final class LocationSidebar extends VBox {

    LocationSidebar() {
        getStyleClass().add("location-sidebar");

        var search = new CustomTextField();
        search.setPromptText("Search for a city");
        search.setLeft(new FontIcon(Feather.SEARCH));
        search.getStyleClass().add(Styles.ROUNDED);
        search.setDisable(true); // enabled in milestone 4

        var places = new ListView<String>();
        places.getStyleClass().addAll(Styles.BG_SUBTLE, Tweaks.EDGE_TO_EDGE, "places");
        var empty = new Label("No saved places yet");
        empty.getStyleClass().add(Styles.TEXT_MUTED);
        places.setPlaceholder(empty);
        VBox.setVgrow(places, Priority.ALWAYS);

        getChildren().addAll(search, places);
    }
}
