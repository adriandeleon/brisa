package dev.brisa.ui.locations;

import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.Sky;
import dev.brisa.ui.TemperatureLabel;
import dev.brisa.util.Messages;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/// A saved place shown as a mini weather card. Cards can be dragged to reorder.
final class PlaceCell extends ListCell<Location> {

    /// Must be a singleton: creating two DataFormats with the same id throws.
    private static final DataFormat INDEX = new DataFormat("application/x-brisa-place-index");

    private final LocationsViewModel vm;
    private final ObservableValue<UnitFormatter> units;

    private final Label name = new Label();
    private final Label subtitle = new Label();
    private final Label condition = new Label();
    private final TemperatureLabel temperature = new TemperatureLabel("place-temp", Pos.BASELINE_RIGHT);
    private final Label highLow = new Label();
    private final HBox card;

    PlaceCell(LocationsViewModel vm, ObservableValue<UnitFormatter> units) {
        this.vm = vm;
        this.units = units;
        getStyleClass().add("place-cell");
        // Let the list's width, not the text, decide the card width (no horizontal scrolling).
        setPrefWidth(0);

        name.getStyleClass().add("place-name");
        subtitle.getStyleClass().add("place-subtitle");
        condition.getStyleClass().add("place-condition");
        highLow.getStyleClass().add("place-high-low");

        var spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        var left = new VBox(name, subtitle, spacer, condition);
        left.setMinWidth(0);
        var right = new VBox(temperature, highLow);
        right.getStyleClass().add("place-right");
        right.setMinWidth(Region.USE_PREF_SIZE); // the place name truncates first, never the temperature
        HBox.setHgrow(left, Priority.ALWAYS);
        card = new HBox(left, right);
        card.getStyleClass().add("place-card");

        setupDragAndDrop();
    }

    @Override
    protected void updateItem(Location location, boolean empty) {
        super.updateItem(location, empty);
        setText(null);
        if (empty || location == null) {
            setGraphic(null);
            setContextMenu(null);
            return;
        }
        name.setText(location.name());
        subtitle.setText(location.subtitle());

        var fmt = units.getValue();
        Weather weather = vm.summaries().get(location);
        if (weather != null) {
            var now = weather.forecast().current();
            Sky.apply(card, now.code().condition(), now.isDay());
            setSkyState(true);
            temperature.set(fmt, now.temperature());
            condition.setText(now.code().label());
            highLow.setText(weather.forecast().today()
                .map(d -> Messages.format("place.highLow", fmt.temperature(d.temperatureMax()), fmt.temperature(d.temperatureMin())))
                .orElse(""));
        } else {
            Sky.clear(card);
            setSkyState(false);
            temperature.setMissing();
            condition.setText("");
            highLow.setText("");
        }
        setGraphic(card);
        setContextMenu(contextMenu(location));
        setAccessibleText(weather != null
            ? Messages.format("place.accessible", location.name(), temperature.text(), condition.getText())
            : location.name());
    }

    /// JavaFX CSS has no `:not()`, so the two states get explicit classes.
    private void setSkyState(boolean hasSky) {
        card.getStyleClass().removeAll("has-sky", "no-sky");
        card.getStyleClass().add(hasSky ? "has-sky" : "no-sky");
    }

    private ContextMenu contextMenu(Location location) {
        int index = getIndex();
        var up = new MenuItem(Messages.get("place.menu.moveUp"));
        up.setDisable(index <= 0);
        up.setOnAction(_ -> vm.move(index, index - 1));
        var down = new MenuItem(Messages.get("place.menu.moveDown"));
        down.setDisable(index >= vm.saved().size() - 1);
        down.setOnAction(_ -> vm.move(index, index + 1));
        var remove = new MenuItem(Messages.get("place.menu.remove"));
        remove.setOnAction(_ -> vm.remove(location));
        return new ContextMenu(up, down, new SeparatorMenuItem(), remove);
    }

    private void setupDragAndDrop() {
        setOnDragDetected(e -> {
            if (isEmpty() || getItem() == null) {
                return;
            }
            var board = startDragAndDrop(TransferMode.MOVE);
            var content = new ClipboardContent();
            content.put(INDEX, getIndex());
            board.setContent(content);
            board.setDragView(card.snapshot(null, null));
            e.consume();
        });
        setOnDragOver(e -> {
            if (e.getGestureSource() != this && e.getDragboard().hasContent(INDEX)) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        setOnDragEntered(e -> {
            if (e.getGestureSource() != this && e.getDragboard().hasContent(INDEX)) {
                getStyleClass().add("drop-target");
            }
        });
        setOnDragExited(_ -> getStyleClass().remove("drop-target"));
        setOnDragDropped(e -> {
            var board = e.getDragboard();
            boolean done = false;
            if (board.getContent(INDEX) instanceof Integer from) {
                int to = isEmpty() ? vm.saved().size() - 1 : getIndex();
                vm.move(from, to);
                done = true;
            }
            e.setDropCompleted(done);
            e.consume();
        });
    }
}
