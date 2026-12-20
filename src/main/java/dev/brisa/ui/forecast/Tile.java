package dev.brisa.ui.forecast;

import atlantafx.base.theme.Styles;
import dev.brisa.util.Messages;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Locale;

/// A macOS-style condition tile: small titled header, big value, optional
/// visual, and a one-line explanation at the bottom.
final class Tile extends VBox {

    private final String title;
    private final String value;
    private final String caption;

    Tile(Ikon ikon, String title, String value, Node visual, String caption) {
        getStyleClass().add("tile");

        var icon = new FontIcon(ikon);
        icon.getStyleClass().add("tile-icon");
        var heading = new Label(title.toUpperCase(Locale.getDefault(Locale.Category.DISPLAY)));
        heading.getStyleClass().addAll(Styles.TEXT_SMALL, "tile-title");
        var header = new HBox(icon, heading);
        header.getStyleClass().add("tile-header");

        var valueLabel = new Label(value);
        valueLabel.getStyleClass().add("tile-value");

        var spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        var captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("tile-caption");
        captionLabel.setWrapText(true);

        getChildren().addAll(header, valueLabel);
        if (visual != null) {
            getChildren().add(visual);
        }
        getChildren().addAll(spacer, captionLabel);

        setFocusTraversable(true);
        setAccessibleRole(AccessibleRole.TEXT);
        this.title = title;
        this.value = value;
        this.caption = caption;
        speak(null);
    }

    private void speak(String level) {
        boolean hasCaption = !caption.isBlank();
        if (level == null) {
            setAccessibleText(hasCaption ? Messages.format("tile.spokenCaption", title, value, caption)
                : Messages.format("tile.spoken", title, value));
        } else {
            setAccessibleText(hasCaption ? Messages.format("tile.spokenLevelCaption", title, value, level, caption)
                : Messages.format("tile.spokenLevel", title, value, level));
        }
    }

    /// Adds a short level word (e.g. "Moderate") under the value and to the spoken text.
    void addLevel(String level) {
        var label = new Label(level);
        label.getStyleClass().add("tile-level");
        getChildren().add(2, label);
        speak(level);
    }
}
