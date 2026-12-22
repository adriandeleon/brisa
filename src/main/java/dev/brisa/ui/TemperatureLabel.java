package dev.brisa.ui;

import dev.brisa.domain.UnitFormatter;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/// A temperature in the primary scale, with the secondary scale (when one is chosen)
/// beside it in a smaller font, sharing the baseline: "21° 70°F".
///
/// The primary label takes the caller's style class; the secondary one is styled with
/// `.temp-secondary` in `brisa.css`, sized per place with a descendant selector.
public final class TemperatureLabel extends HBox {

    private final Label primary = new Label();
    private final Label secondary = new Label();

    public TemperatureLabel(String primaryStyleClass, Pos alignment) {
        getStyleClass().add("temperature-label");
        primary.getStyleClass().add(primaryStyleClass);
        secondary.getStyleClass().add("temp-secondary");
        secondary.managedProperty().bind(secondary.visibleProperty());
        secondary.setVisible(false);
        setAlignment(alignment);
        getChildren().addAll(primary, secondary);
    }

    public void set(UnitFormatter units, double celsius) {
        primary.setText(units.temperature(celsius));
        String other = units.secondaryTemperature(celsius);
        secondary.setText(other);
        secondary.setVisible(!other.isEmpty());
        setAccessibleText(units.temperatures(celsius));
    }

    public void setMissing() {
        primary.setText(UnitFormatter.MISSING);
        secondary.setText("");
        secondary.setVisible(false);
        setAccessibleText(UnitFormatter.MISSING);
    }

    /// The temperatures as plain text, e.g. "21° (70°F)".
    public String text() {
        return getAccessibleText();
    }
}
