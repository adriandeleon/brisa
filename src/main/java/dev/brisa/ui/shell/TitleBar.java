package dev.brisa.ui.shell;

import atlantafx.base.theme.Styles;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.settings.Shortcuts;
import dev.brisa.ui.settings.Shortcuts.Action;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.HeaderDragType;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.Consumer;

/// The window's top bar: sidebar toggle and menu bar on the left, the app title in
/// the middle, refresh on the right.
///
/// Built on JavaFX's [HeaderBar], so when the stage uses `StageStyle.EXTENDED` it
/// doubles as the title bar: the system window buttons are drawn inside it (traffic
/// lights on the left on macOS, caption buttons on the right elsewhere) and its empty
/// areas drag the window. With a regular decorated stage it is an ordinary toolbar
/// below the system title bar, and the duplicate title is hidden.
///
/// On macOS the menus move to the system menu bar at the top of the screen.
final class TitleBar extends HeaderBar {

    private final MenuBar menuBar;

    /// @param integrated whether the stage draws its window controls inside this bar
    /// @param perform    runs an app action (the same ones as the keyboard shortcuts)
    TitleBar(BooleanProperty sidebarShown, ForecastViewModel forecast,
             ObservableBooleanValue integrated, Consumer<Action> perform, Runnable showAbout) {
        getStyleClass().add("header-bar");

        var sidebarToggle = iconButton(Feather.SIDEBAR, "Show or hide sidebar (F9)");
        sidebarToggle.setOnAction(_ -> sidebarShown.set(!sidebarShown.get()));

        menuBar = new MenuBar(
            new Menu("_File", null,
                item("_Search for a Place…", Action.SEARCH, perform),
                refreshItem(forecast, perform),
                new SeparatorMenuItem(),
                item("_Preferences", Action.PREFERENCES, perform),
                new SeparatorMenuItem(),
                item("_Quit", Action.QUIT, perform)),
            new Menu("_View", null,
                sidebarItem(sidebarShown),
                new SeparatorMenuItem(),
                item("Pre_vious Place", Action.PREVIOUS_PLACE, perform),
                item("_Next Place", Action.NEXT_PLACE, perform)),
            new Menu("_Help", null,
                item("_Keyboard Shortcuts", Action.SHORTCUTS, perform),
                new SeparatorMenuItem(),
                item("_About Brisa", showAbout)));
        menuBar.setUseSystemMenuBar(true); // only has an effect on macOS
        menuBar.setMinWidth(USE_PREF_SIZE);

        var left = new HBox(sidebarToggle, menuBar);
        left.getStyleClass().add("header-start");
        left.setAlignment(Pos.CENTER_LEFT);

        var title = new Label("Brisa");
        title.getStyleClass().addAll(Styles.TITLE_4, "header-title");
        title.visibleProperty().bind(integrated);
        title.managedProperty().bind(integrated);

        var refresh = iconButton(Feather.REFRESH_CW,
            "Refresh (" + Shortcuts.primaryKeys(Action.REFRESH).getDisplayText() + ")");
        refresh.setOnAction(_ -> perform.accept(Action.REFRESH));
        refresh.disableProperty().bind(forecast.loadingProperty().or(forecast.locationProperty().isNull()));

        var right = new HBox(refresh);
        right.getStyleClass().add("header-end");
        right.setAlignment(Pos.CENTER_RIGHT);

        // Empty space in the bar moves the window; the boxes and the title are opaque to
        // mouse events, so mark them draggable too (but not the buttons inside them).
        for (var node : new Node[]{left, title, right}) {
            HeaderBar.setDragType(node, HeaderDragType.DRAGGABLE);
        }

        setLeft(left);
        setCenter(title);
        setRight(right);
    }

    MenuBar menuBar() {
        return menuBar;
    }

    private static Button iconButton(Feather icon, String description) {
        var button = new Button(null, new FontIcon(icon));
        button.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        button.setTooltip(new Tooltip(description));
        button.setAccessibleText(description);
        return button;
    }

    /// A menu item for a global action, showing (and handling) its primary shortcut.
    private static MenuItem item(String text, Action action, Consumer<Action> perform) {
        var item = new MenuItem(text);
        item.setAccelerator(Shortcuts.primaryKeys(action));
        item.setOnAction(_ -> perform.accept(action));
        return item;
    }

    private static MenuItem item(String text, Runnable action) {
        var item = new MenuItem(text);
        item.setOnAction(_ -> action.run());
        return item;
    }

    private static MenuItem refreshItem(ForecastViewModel forecast, Consumer<Action> perform) {
        var item = item("_Refresh", Action.REFRESH, perform);
        item.disableProperty().bind(forecast.loadingProperty().or(forecast.locationProperty().isNull()));
        return item;
    }

    private static CheckMenuItem sidebarItem(BooleanProperty sidebarShown) {
        var item = new CheckMenuItem("Show _Sidebar");
        item.setAccelerator(Shortcuts.primaryKeys(Action.TOGGLE_SIDEBAR));
        item.selectedProperty().bindBidirectional(sidebarShown);
        return item;
    }
}
