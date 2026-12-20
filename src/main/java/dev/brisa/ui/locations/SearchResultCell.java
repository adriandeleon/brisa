package dev.brisa.ui.locations;

import dev.brisa.domain.Location;
import dev.brisa.util.Messages;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/// A place-search result: name, region/country, and a check mark if already saved.
final class SearchResultCell extends ListCell<Location> {

    private final LocationsViewModel vm;
    private final Label name = new Label();
    private final Label subtitle = new Label();
    private final FontIcon check = new FontIcon(Feather.CHECK);
    private final HBox row;

    SearchResultCell(LocationsViewModel vm) {
        this.vm = vm;
        getStyleClass().add("search-result-cell");
        setPrefWidth(0);
        name.getStyleClass().add("result-name");
        subtitle.getStyleClass().add("result-subtitle");
        check.getStyleClass().add("result-saved");
        var text = new VBox(name, subtitle);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        row = new HBox(text, check);
        row.getStyleClass().add("result-row");
    }

    @Override
    protected void updateItem(Location location, boolean empty) {
        super.updateItem(location, empty);
        setText(null);
        if (empty || location == null) {
            setGraphic(null);
            return;
        }
        name.setText(location.name());
        subtitle.setText(location.subtitle());
        check.setVisible(vm.isSaved(location));
        setGraphic(row);
        setAccessibleText(Messages.format(vm.isSaved(location) ? "search.result.accessibleSaved" : "search.result.accessible",
            location.name(), location.subtitle()));
    }
}
