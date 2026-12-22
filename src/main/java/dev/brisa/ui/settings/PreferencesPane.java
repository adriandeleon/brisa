package dev.brisa.ui.settings;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import dev.brisa.app.AppSettings;
import dev.brisa.app.Appearance;
import dev.brisa.app.ThemeFamily;
import dev.brisa.domain.TemperatureMode;
import dev.brisa.domain.TemperatureUnit;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.Segmented;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ObservableStringValue;
import javafx.css.PseudoClass;
import javafx.beans.property.ObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;


/// GNOME-style preferences: grouped rows with a title, a description and a control.
/// Changes apply immediately (there is no Save button).
public final class PreferencesPane extends VBox {

    private static final PseudoClass PROBLEM = PseudoClass.getPseudoClass("problem");

    /// @param trayProblem why the tray icon isn't shown although switched on, or empty
    public PreferencesPane(AppSettings settings, ObservableStringValue trayProblem) {
        getStyleClass().add("preferences");

        var title = new Label("Preferences");
        title.getStyleClass().add(Styles.TITLE_3);

        getChildren().addAll(
            title,
            group("Units & time",
                row("Temperature", "Both shows the second scale smaller, beside the first.",
                    Segmented.of(TemperatureMode.values(), TemperatureMode::displayName, settings.temperatureProperty())),
                primaryTemperatureRow(settings),
                row("Units", "Wind, rain, pressure and distance.",
                    Segmented.of(UnitSystem.values(), u -> u == UnitSystem.METRIC ? "Metric" : "Imperial",
                        settings.unitsProperty())),
                row("Time format", "Automatic follows your region settings.",
                    Segmented.of(HourCycle.values(), HourCycle::displayName, settings.hourCycleProperty()))),
            group("Appearance",
                row("Style", "Follow the system, or always use light or dark.",
                    Segmented.of(Appearance.values(), a -> a == Appearance.SYSTEM ? "System" : a.displayName(),
                        settings.appearanceProperty())),
                row("Theme", "Color palette.", themePicker(settings.themeProperty())),
                row("Reduce motion", "Show still weather backgrounds and skip transitions.",
                    toggle(settings.reduceMotionProperty()))),
            group("Forecast",
                row("Day details", "Charts of temperature, rain, wind and more for the day you pick in the 10-day forecast.",
                    toggle(settings.dayDetailProperty())),
                row("Detail tiles", "Feels like, UV index, wind, sunrise and sunset, humidity, pressure and air quality.",
                    toggle(settings.detailTilesProperty()))),
            group("Window",
                titleBarRow(settings),
                trayRow(settings, trayProblem),
                closeToTrayRow(settings))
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

    private static ToggleSwitch toggle(BooleanProperty property) {
        var toggle = new ToggleSwitch();
        toggle.selectedProperty().bindBidirectional(property);
        return toggle;
    }

    /// Shown only while both temperature scales are.
    private static HBox primaryTemperatureRow(AppSettings settings) {
        var row = row("Primary temperature", "Shown large; the other scale appears smaller beside it.",
            Segmented.of(TemperatureUnit.values(), TemperatureUnit::displayName, settings.primaryTemperatureProperty()));
        var both = settings.temperatureProperty().isEqualTo(TemperatureMode.BOTH);
        row.visibleProperty().bind(both);
        row.managedProperty().bind(both);
        return row;
    }

    private static HBox trayRow(AppSettings settings, ObservableStringValue problem) {
        var row = row("Show in system tray", "The current weather for the selected place, at a glance.",
            toggle(settings.trayIconProperty()));
        // The description turns into the reason when the icon can't be shown.
        var text = (VBox) row.getChildren().getFirst();
        var description = (Label) text.getChildren().get(1);
        String normal = description.getText();
        description.textProperty().bind(Bindings.createStringBinding(
            () -> problem.get() == null || problem.get().isEmpty() ? normal : problem.get(), problem));
        description.pseudoClassStateChanged(PROBLEM, false);
        problem.addListener((_, _, p) -> description.pseudoClassStateChanged(PROBLEM, p != null && !p.isEmpty()));
        description.pseudoClassStateChanged(PROBLEM, problem.get() != null && !problem.get().isEmpty());
        return row;
    }

    private static HBox closeToTrayRow(AppSettings settings) {
        var toggle = toggle(settings.closeToTrayProperty());
        toggle.disableProperty().bind(settings.trayIconProperty().not());
        return row("Close to tray", "Closing the window keeps Brisa running in the tray.", toggle);
    }

    private static HBox titleBarRow(AppSettings settings) {
        boolean supported = Platform.isSupported(ConditionalFeature.EXTENDED_WINDOW);
        var toggle = toggle(settings.integratedTitleBarProperty());
        toggle.setDisable(!supported);
        return row("Integrated title bar",
            supported
                ? "Put the window buttons in the app's header instead of a separate system title bar."
                : "Not supported on this system; the system title bar is used.",
            toggle);
    }
}
