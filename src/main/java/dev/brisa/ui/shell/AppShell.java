package dev.brisa.ui.shell;

import atlantafx.base.controls.ModalPane;
import atlantafx.base.layout.ModalBox;
import atlantafx.base.theme.Tweaks;
import dev.brisa.app.AppSettings;
import dev.brisa.ui.forecast.ForecastView;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationSidebar;
import dev.brisa.ui.locations.LocationsViewModel;
import dev.brisa.ui.settings.PreferencesPane;
import dev.brisa.ui.settings.Shortcuts.Action;
import dev.brisa.ui.settings.ShortcutsPane;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.util.Objects;
import java.util.function.Consumer;

/// Top-level layout: the title bar across the top; below it a collapsible sidebar,
/// the forecast, and an overlay layer for in-window dialogs (preferences, shortcuts,
/// about). The title bar stays above the overlay so the window controls and menus
/// keep working while a dialog is open.
///
/// The sidebar hides automatically when the window gets narrower than
/// [#COMPACT_WIDTH] and can also be toggled from the header bar or with F9.
public final class AppShell extends BorderPane {

    static final double COMPACT_WIDTH = 820;
    /// Space kept between a dialog and the window's edges.
    private static final double DIALOG_MARGIN = 32;

    private final BooleanProperty sidebarShown = new SimpleBooleanProperty(true);
    private final LocationSidebar sidebar;
    private final ModalPane overlay = new ModalPane();
    private final AppSettings settings;
    private final ForecastViewModel forecast;
    private final LocationsViewModel locations;
    private final TitleBar titleBar;
    private final ObservableStringValue trayProblem;

    /// @param integratedTitleBar whether the window draws its controls in the title bar
    /// @param trayProblem        why the tray icon is missing although switched on, or empty
    /// @param openLink           opens a URL in the user's browser (About dialog credits)
    public AppShell(AppSettings settings, ForecastViewModel forecast, LocationsViewModel locations,
                    ObservableBooleanValue integratedTitleBar, ObservableStringValue trayProblem,
                    Consumer<String> openLink) {
        this.trayProblem = Objects.requireNonNull(trayProblem);
        this.settings = Objects.requireNonNull(settings);
        this.forecast = Objects.requireNonNull(forecast);
        this.locations = Objects.requireNonNull(locations);
        getStyleClass().add("app-shell");
        getStylesheets().addAll(
            css("/dev/brisa/ui/brisa.css"),
            css("/dev/brisa/ui/shell/shell.css"),
            css("/dev/brisa/ui/settings/settings.css"));

        sidebar = new LocationSidebar(locations, forecast.formatterProperty());
        sidebar.visibleProperty().bind(sidebarShown);
        sidebar.managedProperty().bind(sidebarShown);

        titleBar = new TitleBar(sidebarShown, forecast, integratedTitleBar, this::perform,
            () -> {
                overlay.hide(true);
                showAbout(openLink);
            });
        var content = new ForecastView(forecast, this::focusSearch);

        var main = new BorderPane(content);
        main.getStyleClass().add("main-area");

        var layout = new BorderPane(main);
        layout.setLeft(sidebar);

        overlay.setAlignment(Pos.CENTER);
        overlay.usePredefinedTransitionFactories(null);

        setTop(titleBar);
        setCenter(new StackPane(layout, overlay));

        // Auto-collapse on the first layout and whenever the threshold is crossed,
        // so a manual toggle sticks while the user resizes within the same size class.
        widthProperty().addListener((_, oldW, newW) -> {
            boolean firstLayout = oldW.doubleValue() <= 0;
            boolean wasCompact = oldW.doubleValue() < COMPACT_WIDTH;
            boolean isCompact = newW.doubleValue() < COMPACT_WIDTH;
            if (firstLayout || wasCompact != isCompact) {
                sidebarShown.set(!isCompact);
            }
        });
    }

    private static String css(String path) {
        return Objects.requireNonNull(AppShell.class.getResource(path), path).toExternalForm();
    }

    /// Reveals the sidebar if needed and focuses the place search field.
    public void focusSearch() {
        overlay.hide(true);
        sidebarShown.set(true);
        sidebar.focusSearch();
    }

    /// Runs a global action from the menus or a keyboard shortcut, closing any open
    /// dialog first so the result is visible.
    public void perform(Action action) {
        switch (action) {
            case SEARCH -> focusSearch();
            case REFRESH -> {
                overlay.hide(true);
                forecast.refresh();
            }
            case PREVIOUS_PLACE -> {
                overlay.hide(true);
                locations.selectOffset(-1);
            }
            case NEXT_PLACE -> {
                overlay.hide(true);
                locations.selectOffset(1);
            }
            case TOGGLE_SIDEBAR -> toggleSidebar();
            case PREFERENCES -> showPreferences();
            case SHORTCUTS -> showShortcuts();
            case QUIT -> Platform.exit();
        }
    }

    /// Selects the saved place at `index` (Ctrl+1…9).
    public void selectPlace(int index) {
        overlay.hide(true);
        locations.selectIndex(index);
    }

    public void toggleSidebar() {
        sidebarShown.set(!sidebarShown.get());
    }

    public void showPreferences() {
        var preferences = new PreferencesPane(settings, trayProblem, Platform.getPreferences().reducedMotionProperty());
        show(fitToWindow(preferences), 560);
        preferences.requestFocus();
    }

    /// Wraps a tall dialog so it scrolls when the window is too short for it: as tall as
    /// its content, but never taller than the window minus a margin.
    private ScrollPane fitToWindow(Node content) {
        var scroll = new ScrollPane(content) {
            @Override
            protected double computePrefHeight(double width) {
                double pref = super.computePrefHeight(width);
                double limit = overlay.getHeight() - 2 * DIALOG_MARGIN;
                return limit > 0 ? Math.min(pref, limit) : pref;
            }
        };
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add(Tweaks.EDGE_TO_EDGE);
        InvalidationListener relayout = _ -> scroll.requestLayout();
        overlay.heightProperty().addListener(new WeakInvalidationListener(relayout));
        scroll.getProperties().put(InvalidationListener.class, relayout);
        return scroll;
    }

    public void showShortcuts() {
        show(new ShortcutsPane(), 520);
    }

    private void showAbout(Consumer<String> openLink) {
        show(new AboutPane(openLink), 460);
    }

    private void show(Node content, double width) {
        var box = new ModalBox(overlay, content);
        box.getStyleClass().add("overlay-box");
        box.setMaxWidth(width);
        box.setMaxHeight(USE_PREF_SIZE);
        overlay.show(box);
        content.requestFocus();
    }
}
