package dev.brisa.ui.locations;

import dev.brisa.data.Coordinates;
import dev.brisa.domain.Location;
import dev.brisa.service.LocationStore;
import dev.brisa.service.Weather;
import dev.brisa.util.Messages;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;

/// Saved places, the current selection, and place search.
///
/// Work runs on `background`; results are applied on `fx` (the FX thread in the
/// app, a direct executor in tests). Every change to the list or selection is persisted.
public final class LocationsViewModel {

    private static final System.Logger LOG = System.getLogger(LocationsViewModel.class.getName());

    @FunctionalInterface
    public interface Search {
        List<Location> search(String query) throws IOException;
    }

    public enum SearchState { IDLE, SEARCHING, DONE, FAILED }

    private final LocationStore store;
    private final Search searcher;
    private final Function<Location, CompletableFuture<Weather>> weatherLoader;
    private final Executor background;
    private final Executor fx;

    private final ObservableList<Location> saved = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<Location> selected = new ReadOnlyObjectWrapper<>();
    private final ObservableMap<Location, Weather> summaries = FXCollections.observableHashMap();

    private final ObservableList<Location> results = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<SearchState> searchState = new ReadOnlyObjectWrapper<>(SearchState.IDLE);
    private final ReadOnlyStringWrapper searchMessage = new ReadOnlyStringWrapper("");
    private long searchGeneration;

    private final ObservableList<Location> savedView = FXCollections.unmodifiableObservableList(saved);
    private final ObservableMap<Location, Weather> summariesView = FXCollections.unmodifiableObservableMap(summaries);
    private final ObservableList<Location> resultsView = FXCollections.unmodifiableObservableList(results);

    public LocationsViewModel(LocationStore store, Search searcher,
                              Function<Location, CompletableFuture<Weather>> weatherLoader,
                              Executor background, Executor fx) {
        this.store = Objects.requireNonNull(store);
        this.searcher = Objects.requireNonNull(searcher);
        this.weatherLoader = Objects.requireNonNull(weatherLoader);
        this.background = Objects.requireNonNull(background);
        this.fx = Objects.requireNonNull(fx);
    }

    /// Loads saved places. Summaries are fetched for all but the selected place,
    /// whose full forecast is loaded by the forecast screen and fed back via [#updateSummary].
    public void restore() {
        var state = store.load();
        saved.setAll(state.locations());
        selected.set(state.selected() >= 0 ? saved.get(state.selected()) : null);
        refreshSummaries();
    }

    // ---- saved places ----------------------------------------------------

    /// Adds a place (unless already saved) and selects it.
    public void add(Location location) {
        var existing = find(location);
        if (existing == null) {
            saved.add(location);
            existing = location;
        }
        selected.set(existing);
        persist();
    }

    public void select(Location location) {
        if (location != null && !saved.contains(location)) {
            throw new IllegalArgumentException("Not a saved location: " + location.name());
        }
        if (!Objects.equals(selected.get(), location)) {
            selected.set(location);
            persist();
        }
    }

    /// Removes a place. If it was selected, the next place (or the previous, at the end) is selected.
    public void remove(Location location) {
        int index = saved.indexOf(location);
        if (index < 0) {
            return;
        }
        saved.remove(index);
        summaries.remove(location);
        if (location.equals(selected.get())) {
            selected.set(saved.isEmpty() ? null : saved.get(Math.min(index, saved.size() - 1)));
        }
        persist();
    }

    public void move(int from, int to) {
        if (from == to || from < 0 || from >= saved.size() || to < 0 || to >= saved.size()) {
            return;
        }
        var location = saved.remove(from);
        saved.add(to, location);
        persist();
    }

    /// Selects the place at `index` (0-based), if it exists.
    public void selectIndex(int index) {
        if (index >= 0 && index < saved.size()) {
            select(saved.get(index));
        }
    }

    /// Selects the previous (-1) or next (+1) place, wrapping around.
    public void selectOffset(int delta) {
        if (saved.isEmpty()) {
            return;
        }
        int current = saved.indexOf(selected.get());
        int next = current < 0 ? 0 : Math.floorMod(current + delta, saved.size());
        select(saved.get(next));
    }

    /// Re-requests summaries for all places except the selected one. Fresh cache entries
    /// are reused, so this only hits the network for expired data.
    public void refreshSummaries() {
        for (var location : List.copyOf(saved)) {
            if (!location.equals(selected.get())) {
                loadSummary(location);
            }
        }
    }

    public boolean isSaved(Location location) {
        return find(location) != null;
    }

    /// Records fresh weather for a saved place (e.g. after the forecast screen loads it).
    public void updateSummary(Weather weather) {
        var location = weather.forecast().location();
        if (saved.contains(location)) {
            summaries.put(location, weather);
        }
    }

    private void loadSummary(Location location) {
        weatherLoader.apply(location).whenComplete((weather, failure) -> {
            if (failure == null) {
                fx.execute(() -> updateSummary(weather));
            }
        });
    }

    /// Same place: equal GeoNames id, or equal coordinates for id-less locations.
    private Location find(Location location) {
        for (var l : saved) {
            if (location.id() != 0 ? l.id() == location.id() : sameCoordinates(l, location)) {
                return l;
            }
        }
        return null;
    }

    private static boolean sameCoordinates(Location a, Location b) {
        return Coordinates.format(a.latitude()).equals(Coordinates.format(b.latitude()))
            && Coordinates.format(a.longitude()).equals(Coordinates.format(b.longitude()));
    }

    private void persist() {
        try {
            store.save(new LocationStore.Saved(saved, saved.indexOf(selected.get())));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not save locations: " + e.getMessage());
        }
    }

    // ---- search -----------------------------------------------------------

    /// Starts a search; results of any earlier, slower search are discarded.
    public void search(String query) {
        long id = ++searchGeneration;
        if (query == null || query.isBlank()) {
            results.clear();
            searchState.set(SearchState.IDLE);
            searchMessage.set("");
            return;
        }
        searchState.set(SearchState.SEARCHING);
        searchMessage.set(Messages.get("search.searching"));
        background.execute(() -> {
            try {
                var found = searcher.search(query);
                fx.execute(() -> {
                    if (id == searchGeneration) {
                        results.setAll(found);
                        searchState.set(SearchState.DONE);
                        searchMessage.set(found.isEmpty() ? Messages.get("search.noResults") : "");
                    }
                });
            } catch (IOException e) {
                fx.execute(() -> {
                    if (id == searchGeneration) {
                        results.clear();
                        searchState.set(SearchState.FAILED);
                        searchMessage.set(Messages.get("search.failed"));
                    }
                });
            }
        });
    }

    public void clearSearch() {
        search("");
    }

    // ---- properties ---------------------------------------------------------

    public ObservableList<Location> saved() { return savedView; }
    public ReadOnlyObjectProperty<Location> selectedProperty() { return selected.getReadOnlyProperty(); }
    public ObservableMap<Location, Weather> summaries() { return summariesView; }
    public ObservableList<Location> results() { return resultsView; }
    public ReadOnlyObjectProperty<SearchState> searchStateProperty() { return searchState.getReadOnlyProperty(); }
    public ReadOnlyStringProperty searchMessageProperty() { return searchMessage.getReadOnlyProperty(); }
}
