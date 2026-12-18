package dev.brisa.ui.settings;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import dev.brisa.app.AppSettings;
import dev.brisa.app.Appearance;
import dev.brisa.app.ThemeFamily;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import javafx.beans.property.ObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/// GNOME-style preferences: grouped rows with a title, a description and a control.
/// Changes apply immediately (there is no Save button).
public final class PreferencesPane extends VBox {

    public PreferencesPane(AppSettings settings) {
        getStyleClass().add("preferences");

        var title = new Label("Preferences");
        title.getStyleClass().add(Styles.TITLE_3);

        getChildren().addAll(
            title,
            group("Units & time",
                row("Units", "Temperature, wind, rain, pressure and distance.",
                    segmented(UnitSystem.values(), u -> u == UnitSystem.METRIC ? "Metric" : "Imperial",
                        settings.unitsProperty())),
                row("Time format", "Automatic follows your region settings.",
                    segmented(HourCycle.values(), HourCycle::displayName, settings.hourCycleProperty()))),
            group("Appearance",
                row("Style", "Follow the system, or always use light or dark.",
                    segmented(Appearance.values(), a -> a == Appearance.SYSTEM ? "System" : a.displayName(),
                        settings.appearanceProperty())),
                row("Theme", "Color palette.", themePicker(settings.themeProperty())),
                row("Reduce motion", "Show still weather backgrounds and skip transitions.",
                    toggle(settings)))
        );
    }

    private static VBox group(String heading, Node... rows) {
        var label = new Label(heading);
        label.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_BOLD, "group-title");
        var box = new VBox(rows);
        box.getStyleClass().add("group-rows");
        if (rows.length > 0) {
            rows[rows.length - 1].getStyleClass().add("last"); // JavaFX CSS has no :last-child
        }
        var group = new VBox(label, box);
        group.getStyleClass().add("group");
        return group;
    }

    private static HBox row(String title, String description, Node control) {
        var t = new Label(title);
        t.getStyleClass().add("row-title");
        var d = new Label(description);
        d.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);
        d.setWrapText(true);
        var text = new VBox(t, d);
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        var row = new HBox(text, control);
        row.getStyleClass().add("row");
        row.setAlignment(Pos.CENTER_LEFT);
        control.setAccessibleText(title);
        return row;
    }

    /// Pill-shaped toggle buttons bound two-way to `property`. One is always selected.
    static <T> HBox segmented(T[] values, Function<T, String> label, ObjectProperty<T> property) {
        var group = new ToggleGroup();
        var box = new HBox();
        box.getStyleClass().add("segmented");
        for (int i = 0; i < values.length; i++) {
            T value = values[i];
            var button = new ToggleButton(label.apply(value));
            button.setUserData(value);
            button.setToggleGroup(group);
            button.getStyleClass().add(values.length == 1 ? Styles.ROUNDED
                : i == 0 ? Styles.LEFT_PILL : i == values.length - 1 ? Styles.RIGHT_PILL : Styles.CENTER_PILL);
            button.setSelected(value == property.get());
            box.getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((_, old, now) -> {
            if (now == null) {
                old.setSelected(true); // clicking the active segment must not clear the choice
            } else {
                @SuppressWarnings("unchecked") T value = (T) now.getUserData();
                property.set(value);
            }
        });
        property.addListener((_, _, value) -> group.getToggles().forEach(t -> t.setSelected(t.getUserData() == value)));
        return box;
    }

    private static ComboBox<ThemeFamily> themePicker(ObjectProperty<ThemeFamily> property) {
        var combo = new ComboBox<ThemeFamily>();
        combo.getItems().setAll(ThemeFamily.values());
        combo.setCellFactory(_ -> new FamilyCell());
        combo.setButtonCell(new FamilyCell());
        combo.valueProperty().bindBidirectional(property);
        return combo;
    }

    private static final class FamilyCell extends ListCell<ThemeFamily> {
        @Override
        protected void updateItem(ThemeFamily item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : item.displayName());
        }
    }

    private static ToggleSwitch toggle(AppSettings settings) {
        var toggle = new ToggleSwitch();
        toggle.selectedProperty().bindBidirectional(settings.reduceMotionProperty());
        return toggle;
    }
}
