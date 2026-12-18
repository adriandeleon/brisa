package dev.brisa.ui.shell;

import dev.brisa.app.ThemeController;
import dev.brisa.ui.forecast.ForecastView;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationSidebar;
import dev.brisa.ui.locations.LocationsViewModel;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.layout.BorderPane;

import java.util.Objects;

/// Top-level layout: collapsible sidebar on the left, header bar and content on the right.
///
/// The sidebar hides automatically when the window gets narrower than
/// [#COMPACT_WIDTH] and can also be toggled from the header bar.
public final class AppShell extends BorderPane {

    static final double COMPACT_WIDTH = 820;

    private final BooleanProperty sidebarShown = new SimpleBooleanProperty(true);
    private final LocationSidebar sidebar;

    public AppShell(ThemeController themes, ForecastViewModel forecast, LocationsViewModel locations) {
        getStyleClass().add("app-shell");
        getStylesheets().addAll(
            Objects.requireNonNull(AppShell.class.getResource("/dev/brisa/ui/brisa.css")).toExternalForm(),
            Objects.requireNonNull(AppShell.class.getResource("shell.css")).toExternalForm());

        sidebar = new LocationSidebar(locations, forecast.formatterProperty());
        sidebar.visibleProperty().bind(sidebarShown);
        sidebar.managedProperty().bind(sidebarShown);

        var header = new HeaderBar(themes, sidebarShown, forecast);
        var content = new ForecastView(forecast, this::focusSearch);

        var main = new BorderPane(content);
        main.setTop(header);
        main.getStyleClass().add("main-area");

        setLeft(sidebar);
        setCenter(main);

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

    /// Reveals the sidebar if needed and focuses the place search field.
    public void focusSearch() {
        sidebarShown.set(true);
        sidebar.focusSearch();
    }
}
