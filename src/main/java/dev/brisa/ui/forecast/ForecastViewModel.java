package dev.brisa.ui.forecast;

import dev.brisa.data.WeatherApiException;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.domain.UnitSystem;
import dev.brisa.service.Weather;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.TimeFormats;
import dev.brisa.util.Messages;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;

/// State for the forecast screen. All properties are updated on the FX thread.
public final class ForecastViewModel {

    private static final System.Logger LOG = System.getLogger(ForecastViewModel.class.getName());

    private final BiFunction<Location, Boolean, CompletableFuture<Weather>> loader;
    private final Executor fxThread;

    private final ReadOnlyObjectWrapper<Location> location = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<Weather> weather = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyBooleanWrapper loading = new ReadOnlyBooleanWrapper();
    private final ReadOnlyObjectWrapper<String> error = new ReadOnlyObjectWrapper<>();
    private final ObjectProperty<UnitFormatter> formatter = new SimpleObjectProperty<>(
        new UnitFormatter(UnitSystem.forLocale(Locale.getDefault()), Locale.getDefault(Locale.Category.FORMAT)));

    private final ObjectProperty<TimeFormats> timeFormats = new SimpleObjectProperty<>(TimeFormats.system());
    private final BooleanProperty reduceMotion = new SimpleBooleanProperty();
    private final ObjectProperty<LocalDate> selectedDate = new SimpleObjectProperty<>();
    private final ObjectProperty<Set<DetailTile>> hiddenTiles = new SimpleObjectProperty<>(Set.of());
    private final BooleanProperty showDayDetail = new SimpleBooleanProperty(true);

    /// Incremented per request so a slow response for an old location can't overwrite a newer one.
    private long generation;

    public ForecastViewModel(WeatherService service) {
        this(service::loadAsync, Platform::runLater);
    }

    /// @param loader   loads weather for a place (`forceRefresh` as the second argument)
    /// @param fxThread runs result handling on the UI thread
    ForecastViewModel(BiFunction<Location, Boolean, CompletableFuture<Weather>> loader, Executor fxThread) {
        this.loader = Objects.requireNonNull(loader);
        this.fxThread = Objects.requireNonNull(fxThread);
    }

    public void load(Location target, boolean forceRefresh) {
        Objects.requireNonNull(target);
        long requestId = ++generation;
        boolean sameLocation = target.equals(location.get());
        location.set(target);
        if (!sameLocation) {
            weather.set(null);
        }
        loading.set(true);
        error.set(null);

        loader.apply(target, forceRefresh).whenComplete((result, failure) -> fxThread.execute(() -> {
            if (requestId != generation) {
                return;
            }
            loading.set(false);
            if (failure != null) {
                error.set(describe(failure));
            } else {
                // Date first, so the weather listener renders with a valid day.
                selectedDate.set(dayToShow(selectedDate.get(), result.forecast(), sameLocation));
                weather.set(result);
            }
        }));
    }

    /// Reloads the current place if its cached data has expired (no-op otherwise).
    /// Used by the periodic background refresh.
    public void revalidate() {
        if (location.get() != null && !loading.get()) {
            load(location.get(), false);
        }
    }

    /// Keeps the selected day across refreshes of the same place, unless it is no longer
    /// in the forecast; otherwise shows today.
    static LocalDate dayToShow(LocalDate current, Forecast forecast, boolean sameLocation) {
        var today = forecast.current().time().toLocalDate();
        boolean stillListed = current != null
            && forecast.daily().stream().anyMatch(d -> d.date().equals(current));
        return sameLocation && stillListed && !current.isBefore(today) ? current : today;
    }

    /// Shows nothing (no place selected). Cancels any in-flight load.
    public void clear() {
        generation++;
        selectedDate.set(null);
        location.set(null);
        weather.set(null);
        loading.set(false);
        error.set(null);
    }

    public void refresh() {
        if (location.get() != null && !loading.get()) {
            load(location.get(), true);
        }
    }

    /// A message for people, not developers: exception text (HTTP statuses, server
    /// reasons, TLS errors) goes to the log instead of the window.
    static String describe(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
            ? failure.getCause() : failure;
        LOG.log(Level.WARNING, "Could not load the weather: " + cause);
        if (cause instanceof UnknownHostException || cause instanceof ConnectException) {
            return Messages.get("error.offline");
        }
        if (cause instanceof HttpTimeoutException) {
            return Messages.get("error.timeout");
        }
        if (cause instanceof WeatherApiException) {
            return Messages.get("error.service");
        }
        if (cause instanceof IOException) {
            return Messages.get("error.unreachable");
        }
        return Messages.get("error.unknown");
    }

    public ReadOnlyObjectProperty<Location> locationProperty() { return location.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Weather> weatherProperty() { return weather.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty loadingProperty() { return loading.getReadOnlyProperty(); }
    /// Message of the last failed load, or null. Data from earlier loads stays visible.
    public ReadOnlyObjectProperty<String> errorProperty() { return error.getReadOnlyProperty(); }
    public ObjectProperty<UnitFormatter> formatterProperty() { return formatter; }
    public ObjectProperty<TimeFormats> timeFormatsProperty() { return timeFormats; }
    public BooleanProperty reduceMotionProperty() { return reduceMotion; }
    /// The day shown in the day-detail section.
    public ObjectProperty<LocalDate> selectedDateProperty() { return selectedDate; }
    /// Detail tiles not to show.
    public ObjectProperty<Set<DetailTile>> hiddenTilesProperty() { return hiddenTiles; }
    /// Whether to show the selected day's hourly charts.
    public BooleanProperty showDayDetailProperty() { return showDayDetail; }
}
