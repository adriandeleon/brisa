package dev.brisa.app;

import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.tray.BrisaTray;
import dev.brisa.tray.TrayActions;
import dev.brisa.tray.TrayImage;
import dev.brisa.tray.Trays;
import dev.brisa.ui.TrayIconRenderer;
import dev.brisa.ui.forecast.ForecastViewModel;
import dev.brisa.util.Messages;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/// Shows the selected place's current weather as a tray icon while the setting is on,
/// and lets closing the window hide it to the tray.
///
/// Tray backends can block (D-Bus, AWT start-up), so they are created and updated on a
/// single background thread; their callbacks come back to the FX thread here. Implicit
/// exit is turned off only once an icon really exists: hiding the last window with no
/// icon left would leave the app running with no way back to it.
///
/// Quitting while an icon is still being created must not leave it behind: on macOS a
/// live AWT tray icon keeps the process running after the app has quit. So a tray that
/// finishes being created after [#dispose()] is removed at once, wherever it lands.
final class TrayController {

    private static final System.Logger LOG = System.getLogger(TrayController.class.getName());

    private final AppSettings settings;
    private final ForecastViewModel forecast;
    private final MainWindow window;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
        Thread.ofPlatform().daemon().name("brisa-tray").factory());
    private final ReadOnlyStringWrapper problem = new ReadOnlyStringWrapper("");
    /// Set by [#dispose()]; read by the worker too.
    private volatile boolean closed;

    /// FX thread only.
    private BrisaTray tray;
    private boolean installing;
    private Object iconKey;
    private List<TrayImage> icons = List.of();

    TrayController(AppSettings settings, ForecastViewModel forecast, MainWindow window) {
        this.settings = Objects.requireNonNull(settings);
        this.forecast = Objects.requireNonNull(forecast);
        this.window = Objects.requireNonNull(window);

        window.setHideOnClose(() -> tray != null && settings.closeToTrayProperty().get());
        settings.trayIconProperty().addListener((_, _, on) -> apply(on));
        InvalidationListener refresh = _ -> push();
        forecast.weatherProperty().addListener(refresh);
        forecast.locationProperty().addListener(refresh);
        forecast.formatterProperty().addListener(refresh);
    }

    void start() {
        apply(settings.trayIconProperty().get());
    }

    /// Why the tray icon isn't shown although it is switched on; empty otherwise.
    ReadOnlyStringProperty problemProperty() {
        return problem.getReadOnlyProperty();
    }

    private void apply(boolean wanted) {
        if (wanted) {
            install();
        } else {
            uninstall();
        }
    }

    private void install() {
        if (tray != null || installing) {
            return;
        }
        installing = true;
        var actions = new TrayActions(
            () -> Platform.runLater(window::reveal),
            () -> Platform.runLater(forecast::refresh),
            () -> Platform.runLater(Platform::exit));
        worker.execute(() -> {
            var attempt = Trays.create(actions);
            if (closed) {
                attempt.tray().ifPresent(BrisaTray::dispose);
                return;
            }
            Platform.runLater(() -> {
                installing = false;
                if (closed) {
                    attempt.tray().ifPresent(BrisaTray::dispose);
                    return;
                }
                if (attempt.tray().isEmpty()) {
                    problem.set(attempt.reason());
                    return;
                }
                var created = attempt.tray().get();
                if (tray != null || !settings.trayIconProperty().get()) {
                    worker.execute(created::dispose); // switched off meanwhile
                    return;
                }
                tray = created;
                problem.set("");
                Platform.setImplicitExit(false);
                LOG.log(System.Logger.Level.INFO, "Tray icon shown (" + created.backend() + ")");
                iconKey = null;
                push();
            });
        });
    }

    private void uninstall() {
        problem.set("");
        if (tray == null) {
            return;
        }
        var old = tray;
        tray = null;
        worker.execute(old::dispose);
        Platform.setImplicitExit(true);
        window.reveal(); // a window hidden behind the icon that just went would be unreachable
    }

    /// Re-renders the icon (only when the conditions changed) and the status line.
    private void push() {
        if (tray == null || closed) {
            return;
        }
        var weather = forecast.weatherProperty().get();
        var current = weather == null ? null : weather.forecast().current();
        Object key = current == null ? "placeholder" : List.of(current.code(), current.isDay());
        if (!key.equals(iconKey)) {
            icons = current == null
                ? TrayIconRenderer.placeholder()
                : TrayIconRenderer.render(current.code(), current.isDay());
            iconKey = key;
        }
        var line = line(forecast.locationProperty().get(), weather, forecast.formatterProperty().get());
        var target = tray;
        var pictures = icons;
        worker.execute(() -> {
            if (!closed) {
                target.update(pictures, line);
            }
        });
    }

    /// The tooltip and status line, e.g. "Madrid · 21° · Partly cloudy", or with both
    /// scales "Madrid · 21° (70°F) · Partly cloudy".
    static String line(Location place, Weather weather, UnitFormatter units) {
        if (place == null) {
            return Messages.get("tray.line.noPlace");
        }
        if (weather == null || !weather.forecast().location().equals(place)) {
            return Messages.format("tray.line.loading", place.name());
        }
        CurrentConditions now = weather.forecast().current();
        return Messages.format("tray.line", place.name(), units.temperatures(now.temperature()), now.code().label());
    }

    /// Removes the icon on shutdown. A tray still being created is left to finish, not
    /// interrupted (AWT creates it regardless), and removed by the worker as it lands; the
    /// short wait lets that happen before the process ends.
    void dispose() {
        closed = true;
        var old = tray;
        tray = null;
        if (old != null) {
            old.dispose();
        }
        worker.shutdown();
        try {
            if (!worker.awaitTermination(3, TimeUnit.SECONDS)) {
                worker.shutdownNow();
            }
        } catch (InterruptedException e) {
            worker.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
