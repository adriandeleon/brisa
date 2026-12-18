package dev.brisa.ui;

import atlantafx.base.theme.Styles;
import javafx.beans.property.ObjectProperty;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

import java.util.function.Function;

/// Pill-shaped segmented buttons bound two-way to a property. One segment is always selected.
public final class Segmented {

    private Segmented() {}

    public static <T> HBox of(T[] values, Function<T, String> label, ObjectProperty<T> property) {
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
}
