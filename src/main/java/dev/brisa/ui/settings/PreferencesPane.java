package dev.brisa.ui.settings;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import dev.brisa.app.AppSettings;
import dev.brisa.app.Appearance;
import dev.brisa.app.ThemeFamily;
import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.Segmented;
import dev.brisa.ui.forecast.DetailTile;
import dev.brisa.util.Messages;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.WeakChangeListener;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;

/// GNOME-style preferences: grouped rows with a title, a description and a control.
/// Changes apply immediately (there is no Save button).
public final class PreferencesPane extends VBox {

    private static final PseudoClass PROBLEM = PseudoClass.getPseudoClass("problem");

    /// @param trayProblem why the tray icon isn't shown although switched on, or empty
    /// @param systemReducedMotion whether the OS asks for reduced motion, which overrides the setting
    public PreferencesPane(AppSettings settings, ObservableStringValue trayProblem,
                           ObservableBooleanValue systemReducedMotion) {
        getStyleClass().add("preferences");

        var title = new Label(Messages.get("prefs.title"));
        title.getStyleClass().add(Styles.TITLE_3);

        getChildren().addAll(
            title,
            group(Messages.get("prefs.group.unitsTime"),
                row(Messages.get("prefs.units.title"), Messages.get("prefs.units.description"),
                    Segmented.of(UnitSystem.values(), u -> u == UnitSystem.METRIC ? Messages.get("prefs.units.metric") : Messages.get("prefs.units.imperial"),
                        settings.unitsProperty())),
                row(Messages.get("prefs.timeFormat.title"), Messages.get("prefs.timeFormat.description"),
                    Segmented.of(HourCycle.values(), HourCycle::displayName, settings.hourCycleProperty()))),
            group(Messages.get("prefs.group.appearance"),
                row(Messages.get("prefs.style.title"), Messages.get("prefs.style.description"),
                    Segmented.of(Appearance.values(), a -> a == Appearance.SYSTEM ? Messages.get("prefs.style.system") : a.displayName(),
                        settings.appearanceProperty())),
                row(Messages.get("prefs.theme.title"), Messages.get("prefs.theme.description"), themePicker(settings.themeProperty())),
                reduceMotionRow(settings.reduceMotionProperty(), systemReducedMotion)),
            group(Messages.get("prefs.group.details"),
                row(Messages.get("prefs.dayDetail.title"), Messages.get("prefs.dayDetail.description"),
                    toggle(settings.showDayDetailProperty())),
                tilesRow(settings.hiddenTilesProperty())),
            group(Messages.get("prefs.group.window"),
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

    /// While the system asks for reduced motion the switch shows on and can't be changed, and
    /// says why; the user's own setting is kept underneath and shows again when the system stops.
    private static HBox reduceMotionRow(BooleanProperty setting, ObservableBooleanValue system) {
        var toggle = new ToggleSwitch();
        var row = row(Messages.get("prefs.reduceMotion.title"), Messages.get("prefs.reduceMotion.description"),
            toggle);
        var description = (Label) ((VBox) row.getChildren().getFirst()).getChildren().get(1);
        String normal = description.getText();
        Runnable update = () -> {
            boolean forced = system.get();
            toggle.selectedProperty().unbindBidirectional(setting);
            if (forced) {
                toggle.setSelected(true);
            } else {
                toggle.selectedProperty().bindBidirectional(setting);
            }
            toggle.setDisable(forced);
            description.setText(forced ? Messages.get("prefs.reduceMotion.system") : normal);
        };
        // A listener on the pane's own row, so it goes away with the pane.
        InvalidationListener listener = _ -> update.run();
        system.addListener(new WeakInvalidationListener(listener));
        row.getProperties().put(InvalidationListener.class, listener);
        update.run();
        return row;
    }

    /// A checkbox per detail tile, three to a line, ticked for the tiles that show.
    private static VBox tilesRow(ObjectProperty<Set<DetailTile>> hidden) {
        var title = new Label(Messages.get("prefs.tiles.title"));
        title.getStyleClass().add("row-title");
        var description = new Label(Messages.get("prefs.tiles.description"));
        description.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);
        description.setWrapText(true);

        var grid = new GridPane();
        grid.getStyleClass().add("tile-choices");
        var boxes = new EnumMap<DetailTile, CheckBox>(DetailTile.class);
        for (var tile : DetailTile.values()) {
            var box = new CheckBox(tile.label());
            box.setSelected(!hidden.get().contains(tile));
            box.selectedProperty().addListener((_, _, shown) -> {
                var next = EnumSet.noneOf(DetailTile.class);
                next.addAll(hidden.get());
                if (shown) {
                    next.remove(tile);
                } else {
                    next.add(tile);
                }
                if (!next.equals(hidden.get())) {
                    hidden.set(Set.copyOf(next));
                }
            });
            boxes.put(tile, box);
            grid.add(box, tile.ordinal() % 3, tile.ordinal() / 3);
        }
        for (int i = 0; i < 3; i++) {
            var column = new ColumnConstraints();
            column.setPercentWidth(100 / 3.0);
            grid.getColumnConstraints().add(column);
        }

        var row = new VBox(title, description, grid);
        row.getStyleClass().addAll("row", "tiles-row");
        // Follow changes made elsewhere; weakly, so a closed dialog doesn't linger.
        ChangeListener<Set<DetailTile>> follow = (_, _, now) ->
            boxes.forEach((tile, box) -> box.setSelected(!now.contains(tile)));
        hidden.addListener(new WeakChangeListener<>(follow));
        row.getProperties().put(ChangeListener.class, follow);
        return row;
    }

    private static HBox trayRow(AppSettings settings, ObservableStringValue problem) {
        var row = row(Messages.get("prefs.tray.title"), Messages.get("prefs.tray.description"),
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
        return row(Messages.get("prefs.closeToTray.title"), Messages.get("prefs.closeToTray.description"), toggle);
    }

    private static HBox titleBarRow(AppSettings settings) {
        boolean supported = Platform.isSupported(ConditionalFeature.EXTENDED_WINDOW);
        var toggle = toggle(settings.integratedTitleBarProperty());
        toggle.setDisable(!supported);
        return row(Messages.get("prefs.titleBar.title"),
            supported
                ? Messages.get("prefs.titleBar.description")
                : Messages.get("prefs.titleBar.unsupported"),
            toggle);
    }
}
