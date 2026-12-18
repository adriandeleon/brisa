package dev.brisa.ui.shell;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import dev.brisa.ui.forecast.ForecastViewModel;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;


/// GNOME-style header bar: sidebar toggle, title, refresh and the main menu.
final class HeaderBar extends HBox {

    HeaderBar(BooleanProperty sidebarShown, ForecastViewModel forecast,
              Runnable showPreferences, Runnable showShortcuts, Runnable showAbout) {
        getStyleClass().add("header-bar");
        setAlignment(Pos.CENTER_LEFT);

        var sidebarToggle = iconButton(Feather.SIDEBAR, "Show or hide sidebar (F9)");
        sidebarToggle.setOnAction(_ -> sidebarShown.set(!sidebarShown.get()));

        var title = new Label("Brisa");
        title.getStyleClass().add(Styles.TITLE_4);

        var refresh = iconButton(Feather.REFRESH_CW, "Refresh (Ctrl+R)");
        refresh.setOnAction(_ -> forecast.refresh());
        refresh.disableProperty().bind(forecast.loadingProperty().or(forecast.locationProperty().isNull()));

        var menu = new MenuButton(null, new FontIcon(Feather.MENU));
        menu.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT, Tweaks.NO_ARROW);
        menu.setTooltip(new Tooltip("Main menu"));
        menu.setAccessibleText("Main menu");
        menu.getItems().addAll(
            item("Preferences", showPreferences),
            item("Keyboard Shortcuts", showShortcuts),
            new SeparatorMenuItem(),
            item("About Brisa", showAbout));

        getChildren().addAll(sidebarToggle, title, new Spacer(), refresh, menu);
    }

    private static Button iconButton(Feather icon, String description) {
        var button = new Button(null, new FontIcon(icon));
        button.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        button.setTooltip(new Tooltip(description));
        button.setAccessibleText(description);
        return button;
    }

    private static MenuItem item(String text, Runnable action) {
        var item = new MenuItem(text);
        item.setOnAction(_ -> action.run());
        return item;
    }
}
