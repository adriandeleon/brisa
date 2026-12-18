package dev.brisa.ui.shell;

import atlantafx.base.controls.ModalPane;
import atlantafx.base.layout.ModalBox;
import atlantafx.base.theme.Styles;
import dev.brisa.app.AppSettings;
import dev.brisa.ui.forecast.ForecastView;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationSidebar;
import dev.brisa.ui.locations.LocationsViewModel;
import dev.brisa.ui.settings.PreferencesPane;
import dev.brisa.ui.settings.ShortcutsPane;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Objects;
import java.util.function.Consumer;

/// Top-level layout: collapsible sidebar on the left, header bar and content on the
/// right, and an overlay layer for in-window dialogs (preferences, shortcuts, about).
///
/// The sidebar hides automatically when the window gets narrower than
/// [#COMPACT_WIDTH] and can also be toggled from the header bar or with F9.
public final class AppShell extends StackPane {

    static final double COMPACT_WIDTH = 820;

    private final BooleanProperty sidebarShown = new SimpleBooleanProperty(true);
    private final LocationSidebar sidebar;
    private final ModalPane overlay = new ModalPane();
    private final AppSettings settings;

    /// @param openLink opens a URL in the user's browser (About dialog credits)
    public AppShell(AppSettings settings, ForecastViewModel forecast, LocationsViewModel locations,
                    Consumer<String> openLink) {
        this.settings = Objects.requireNonNull(settings);
        getStyleClass().add("app-shell");
        getStylesheets().addAll(
            css("/dev/brisa/ui/brisa.css"),
            css("/dev/brisa/ui/shell/shell.css"),
            css("/dev/brisa/ui/settings/settings.css"));

        sidebar = new LocationSidebar(locations, forecast.formatterProperty());
        sidebar.visibleProperty().bind(sidebarShown);
        sidebar.managedProperty().bind(sidebarShown);

        var header = new HeaderBar(sidebarShown, forecast,
            this::showPreferences, this::showShortcuts, () -> showAbout(openLink));
        var content = new ForecastView(forecast, this::focusSearch);

        var main = new BorderPane(content);
        main.setTop(header);
        main.getStyleClass().add("main-area");

        var layout = new BorderPane(main);
        layout.setLeft(sidebar);

        overlay.setAlignment(Pos.CENTER);
        overlay.usePredefinedTransitionFactories(null);
        getChildren().addAll(layout, overlay);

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

    public void toggleSidebar() {
        sidebarShown.set(!sidebarShown.get());
    }

    public void showPreferences() {
        show(new PreferencesPane(settings), 560);
    }

    public void showShortcuts() {
        show(new ShortcutsPane(), 520);
    }

    private void showAbout(Consumer<String> openLink) {
        var name = new Label("Brisa");
        name.getStyleClass().add(Styles.TITLE_2);
        var tagline = new Label("A desktop weather app built with JavaFX and AtlantaFX.");
        tagline.getStyleClass().add(Styles.TEXT_MUTED);
        tagline.setWrapText(true);
        var data = new Hyperlink("Weather data by Open-Meteo.com (CC BY 4.0)");
        data.setOnAction(_ -> openLink.accept("https://open-meteo.com/"));
        var icons = new Label("Icons: Weather Icons and Feather, via Ikonli.");
        icons.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);
        var box = new VBox(name, tagline, data, icons);
        box.getStyleClass().add("about");
        box.setSpacing(8);
        box.setStyle("-fx-padding: 24px;");
        show(box, 420);
    }

    private void show(Node content, double width) {
        var box = new ModalBox(overlay, content);
        box.getStyleClass().add("overlay-box");
        box.setMaxWidth(width);
        box.setMaxHeight(USE_PREF_SIZE);
        overlay.show(box);
        content.requestFocus();
    }

    /// True while a dialog is open (global shortcuts other than Esc are ignored then).
    public boolean isOverlayShown() {
        return overlay.isDisplay();
    }
}
