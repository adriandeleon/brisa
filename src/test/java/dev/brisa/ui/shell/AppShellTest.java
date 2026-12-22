package dev.brisa.ui.shell;

import dev.brisa.app.AppSettings;
import dev.brisa.app.Settings;
import dev.brisa.app.SettingsStore;
import dev.brisa.data.AirQualityClient;
import dev.brisa.data.OpenMeteoClient;
import dev.brisa.service.LocationStore;
import dev.brisa.service.ResponseCache;
import dev.brisa.service.Weather;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.Fx;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.ui.locations.LocationsViewModel;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The shell on the headless platform, offline: every request fails.
class AppShellTest {

    @TempDir
    Path dir;

    private Stage stage;

    private AppShell shell() {
        var settings = new AppSettings(new SettingsStore(dir.resolve("settings.json"), Settings.defaults(Locale.UK)));
        var clock = Clock.systemUTC();
        var service = new WeatherService(
            new OpenMeteoClient(_ -> { throw new IOException("offline"); }),
            new AirQualityClient(_ -> { throw new IOException("offline"); }),
            new ResponseCache(dir.resolve("cache"), clock), clock, WeatherService.DEFAULT_TTL);
        var locations = new LocationsViewModel(new LocationStore(dir.resolve("locations.json")),
            _ -> List.of(), _ -> new CompletableFuture<Weather>(), Runnable::run, Runnable::run);
        return new AppShell(settings, new ForecastViewModel(service), locations,
            new SimpleBooleanProperty(false), new SimpleStringProperty(""), _ -> {});
    }

    private void show(AppShell shell, double width) {
        stage = new Stage();
        stage.setScene(new Scene(shell, width, 600));
        stage.show();
        shell.applyCss();
        shell.layout();
    }

    /// Resizes the shell itself, as the scene does to its root on the next pulse after the
    /// window is resized. So these tests cover the shell's reaction to its own width, not the
    /// window → scene → root plumbing, which is JavaFX's.
    private static void resize(AppShell shell, double width) {
        shell.resize(width, shell.getHeight());
        shell.layout();
    }

    private static boolean sidebarShown(AppShell shell) {
        Node sidebar = shell.lookup(".location-sidebar");
        return sidebar.isVisible() && sidebar.isManaged();
    }

    @AfterEach
    void hide() throws Exception {
        Fx.run(() -> stage.hide());
    }

    @Test
    void sidebarFollowsTheShellsWidthClassButAManualToggleSticks() throws Exception {
        Fx.run(() -> {
            var shell = shell();
            show(shell, 1100);
            assertTrue(sidebarShown(shell), "wide");

            resize(shell, 700);
            assertFalse(sidebarShown(shell), "collapses when narrow");

            shell.toggleSidebar();
            resize(shell, 760); // still compact: the manual choice stays
            assertTrue(sidebarShown(shell));

            resize(shell, 1100);
            assertTrue(sidebarShown(shell), "wide again");
        });
    }

    @Test
    void startsCollapsedInANarrowWindow() throws Exception {
        Fx.run(() -> {
            var shell = shell();
            show(shell, 700);
            assertFalse(sidebarShown(shell));
        });
    }

    @Test
    void dialogsOpenAndSearchClosesThem() throws Exception {
        Fx.run(() -> {
            var shell = shell();
            show(shell, 1100);
            shell.showPreferences();
            assertTrue(shell.lookup(".overlay-box") != null, "preferences open");
            shell.focusSearch();
            shell.layout();
            assertTrue(sidebarShown(shell));
        });
    }
}
