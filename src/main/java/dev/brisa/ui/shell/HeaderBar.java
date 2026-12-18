package dev.brisa.ui.shell;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import dev.brisa.app.Appearance;
import dev.brisa.app.ThemeController;
import dev.brisa.app.ThemeFamily;
import dev.brisa.ui.forecast.ForecastViewModel;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.Function;

/// GNOME-style header bar: sidebar toggle, title, and actions.
final class HeaderBar extends HBox {

    HeaderBar(ThemeController themes, BooleanProperty sidebarShown, ForecastViewModel forecast) {
        getStyleClass().add("header-bar");
        setAlignment(Pos.CENTER_LEFT);

        var sidebarToggle = new Button(null, new FontIcon(Feather.SIDEBAR));
        sidebarToggle.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        sidebarToggle.setTooltip(new Tooltip("Toggle sidebar"));
        sidebarToggle.setOnAction(_ -> sidebarShown.set(!sidebarShown.get()));

        var title = new Label("Brisa");
        title.getStyleClass().add(Styles.TITLE_4);

        var refresh = new Button(null, new FontIcon(Feather.REFRESH_CW));
        refresh.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        refresh.setTooltip(new Tooltip("Refresh (Ctrl+R)"));
        refresh.setOnAction(_ -> forecast.refresh());
        refresh.disableProperty().bind(forecast.loadingProperty().or(forecast.locationProperty().isNull()));

        var menu = new MenuButton(null, new FontIcon(Feather.MENU));
        menu.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT, Tweaks.NO_ARROW);
        menu.setTooltip(new Tooltip("Main menu"));
        menu.getItems().addAll(
            radioMenu("Appearance", Appearance.values(), Appearance::displayName, themes.appearanceProperty()),
            radioMenu("Theme", ThemeFamily.values(), ThemeFamily::displayName, themes.familyProperty())
        );

        getChildren().addAll(sidebarToggle, title, new Spacer(), refresh, menu);
    }

    private static <T> Menu radioMenu(String text, T[] values, Function<T, String> label,
                                      ObjectProperty<T> property) {
        var menu = new Menu(text);
        var group = new ToggleGroup();
        for (T value : values) {
            var item = new RadioMenuItem(label.apply(value));
            item.setToggleGroup(group);
            item.setSelected(value == property.get());
            item.setOnAction(_ -> property.set(value));
            menu.getItems().add(item);
        }
        return menu;
    }
}
