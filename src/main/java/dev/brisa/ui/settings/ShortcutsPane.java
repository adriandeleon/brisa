package dev.brisa.ui.settings;

import atlantafx.base.theme.Styles;
import dev.brisa.util.Messages;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/// Overlay listing keyboard shortcuts, rendered from [Shortcuts].
public final class ShortcutsPane extends VBox {

    public ShortcutsPane() {
        getStyleClass().add("shortcuts");
        var title = new Label(Messages.get("shortcuts.title"));
        title.getStyleClass().add(Styles.TITLE_3);

        var grid = new GridPane();
        grid.getStyleClass().add("shortcut-grid");
        var keysColumn = new ColumnConstraints();
        keysColumn.setMinWidth(150);
        var descColumn = new ColumnConstraints();
        descColumn.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(keysColumn, descColumn);

        int row = 0;
        for (var shortcut : Shortcuts.GLOBAL) {
            grid.addRow(row++, keys(shortcut.keys().getFirst().getDisplayText()), text(shortcut.description()));
        }
        for (var contextual : Shortcuts.CONTEXTUAL) {
            grid.addRow(row++, keys(contextual[0]), text(contextual[1]));
        }
        getChildren().addAll(title, grid);
    }

    private static Label keys(String text) {
        var label = new Label(text);
        label.getStyleClass().add("keys");
        return label;
    }

    private static Label text(String text) {
        var label = new Label(text);
        label.setWrapText(true);
        return label;
    }
}
