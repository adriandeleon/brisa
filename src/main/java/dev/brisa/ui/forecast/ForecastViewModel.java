package dev.brisa.ui.forecast;

import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.domain.UnitSystem;
import dev.brisa.service.Weather;
import dev.brisa.service.WeatherService;
import dev.brisa.ui.TimeFormats;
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
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletionException;

/// State for the forecast screen. All properties are updated on the FX thread.
public final class ForecastViewModel {

    private final WeatherService service;

    private final ReadOnlyObjectWrapper<Location> location = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<Weather> weather = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyBooleanWrapper loading = new ReadOnlyBooleanWrapper();
    private final ReadOnlyObjectWrapper<String> error = new ReadOnlyObjectWrapper<>();
    private final ObjectProperty<UnitFormatter> formatter = new SimpleObjectProperty<>(
        new UnitFormatter(UnitSystem.forLocale(Locale.getDefault()), Locale.getDefault(Locale.Category.FORMAT)));

    private final ObjectProperty<TimeFormats> timeFormats = new SimpleObjectProperty<>(TimeFormats.system());
    private final BooleanProperty reduceMotion = new SimpleBooleanProperty();

    /// Incremented per request so a slow response for an old location can't overwrite a newer one.
    private long generation;

    public ForecastViewModel(WeatherService service) {
        this.service = Objects.requireNonNull(service);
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

        service.loadAsync(target, forceRefresh).whenComplete((result, failure) -> Platform.runLater(() -> {
            if (requestId != generation) {
                return;
            }
            loading.set(false);
            if (failure != null) {
                error.set(describe(failure));
            } else {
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

    /// Shows nothing (no place selected). Cancels any in-flight load.
    public void clear() {
        generation++;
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

    static String describe(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
            ? failure.getCause() : failure;
        if (cause instanceof UnknownHostException || cause instanceof ConnectException) {
            return "You appear to be offline.";
        }
        if (cause instanceof HttpTimeoutException) {
            return "The weather service took too long to respond.";
        }
        if (cause instanceof IOException && cause.getMessage() != null) {
            return cause.getMessage();
        }
        return "Something went wrong while loading the weather.";
    }

    public ReadOnlyObjectProperty<Location> locationProperty() { return location.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Weather> weatherProperty() { return weather.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty loadingProperty() { return loading.getReadOnlyProperty(); }
    /// Message of the last failed load, or null. Data from earlier loads stays visible.
    public ReadOnlyObjectProperty<String> errorProperty() { return error.getReadOnlyProperty(); }
    public ObjectProperty<UnitFormatter> formatterProperty() { return formatter; }
    public ObjectProperty<TimeFormats> timeFormatsProperty() { return timeFormats; }
    public BooleanProperty reduceMotionProperty() { return reduceMotion; }
}
