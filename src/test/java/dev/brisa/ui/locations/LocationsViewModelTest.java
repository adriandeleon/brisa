package dev.brisa.ui.locations;

import dev.brisa.data.Fixtures;
import dev.brisa.data.OpenMeteoClient;
import dev.brisa.domain.Location;
import dev.brisa.service.LocationStore;
import dev.brisa.service.Weather;
import dev.brisa.ui.locations.LocationsViewModel.SearchState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.ConnectException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocationsViewModelTest {

    static final Location MADRID = Fixtures.MADRID;
    static final Location OSLO = new Location(3143244, "Oslo", "Oslo", "Norway", "NO",
        59.91273, 10.74609, ZoneId.of("Europe/Oslo"));
    static final Location TOKYO = new Location(1850147, "Tokyo", "Tokyo", "Japan", "JP",
        35.6895, 139.69171, ZoneId.of("Asia/Tokyo"));

    @TempDir
    Path dir;

    private LocationStore store;
    private List<Location> summaryRequests;
    private List<Runnable> queued;
    private LocationsViewModel.Search searcher;

    @BeforeEach
    void setUp() {
        store = new LocationStore(dir.resolve("locations.json"));
        summaryRequests = new ArrayList<>();
        queued = new ArrayList<>();
        searcher = query -> List.of(MADRID, OSLO);
    }

    /// Background work runs inline; FX updates too unless `deferFx`, in which case they queue up.
    private LocationsViewModel vm(boolean deferFx) {
        return new LocationsViewModel(store, q -> searcher.search(q),
            location -> {
                summaryRequests.add(location);
                return CompletableFuture.completedFuture(weatherFor(location));
            },
            Runnable::run,
            deferFx ? queued::add : Runnable::run);
    }

    private static Weather weatherFor(Location location) {
        try {
            var forecast = OpenMeteoClient.parse(Fixtures.read("forecast-madrid.json"), location);
            return new Weather(forecast, Optional.empty(), Instant.EPOCH, false);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void addSelectsAndPersists() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);

        assertEquals(List.of(MADRID, OSLO), vm.saved());
        assertEquals(OSLO, vm.selectedProperty().get());
        assertEquals(new LocationStore.Saved(List.of(MADRID, OSLO), 1), store.load());
    }

    @Test
    void addingADuplicateSelectsTheExistingEntry() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);
        var sameIdDifferentLabel = new Location(MADRID.id(), "Madrid (search)", "", "", "",
            MADRID.latitude(), MADRID.longitude(), MADRID.zone());

        vm.add(sameIdDifferentLabel);

        assertEquals(2, vm.saved().size());
        assertEquals(MADRID, vm.selectedProperty().get());
        assertTrue(vm.isSaved(sameIdDifferentLabel));
    }

    @Test
    void removingSelectedSelectsNeighbour() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);
        vm.add(TOKYO);
        vm.select(OSLO);

        vm.remove(OSLO);
        assertEquals(TOKYO, vm.selectedProperty().get(), "next item takes its place");

        vm.remove(TOKYO);
        assertEquals(MADRID, vm.selectedProperty().get(), "previous item when removing the last");

        vm.remove(MADRID);
        assertNull(vm.selectedProperty().get());
        assertEquals(LocationStore.Saved.EMPTY, store.load());
    }

    @Test
    void moveReordersAndIgnoresOutOfRange() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);
        vm.add(TOKYO);

        vm.move(2, 0);
        assertEquals(List.of(TOKYO, MADRID, OSLO), vm.saved());
        vm.move(0, -1);
        vm.move(0, 3);
        assertEquals(List.of(TOKYO, MADRID, OSLO), vm.saved());
        assertEquals(List.of(TOKYO, MADRID, OSLO), store.load().locations());
        assertEquals(TOKYO, vm.selectedProperty().get(), "selection follows the item, not the index");
        assertEquals(0, store.load().selected());
    }

    @Test
    void restoreLoadsSummariesExceptForTheSelectedPlace() throws Exception {
        store.save(new LocationStore.Saved(List.of(MADRID, OSLO, TOKYO), 1));
        var vm = vm(false);

        vm.restore();

        assertEquals(OSLO, vm.selectedProperty().get());
        assertEquals(List.of(MADRID, TOKYO), summaryRequests);
        assertEquals(2, vm.summaries().size());
    }

    @Test
    void summariesOnlyForSavedPlaces() {
        var vm = vm(false);
        vm.add(MADRID);

        vm.updateSummary(weatherFor(OSLO));
        vm.updateSummary(weatherFor(MADRID));

        assertEquals(List.of(MADRID), List.copyOf(vm.summaries().keySet()));
    }

    @Test
    void searchPublishesResults() {
        var vm = vm(false);
        vm.search("mad");

        assertEquals(SearchState.DONE, vm.searchStateProperty().get());
        assertEquals(List.of(MADRID, OSLO), vm.results());
    }

    @Test
    void staleSearchResultsAreDiscarded() {
        var vm = vm(true);
        searcher = query -> query.equals("old") ? List.of(TOKYO) : List.of(MADRID);

        vm.search("old");
        vm.search("new");
        queued.forEach(Runnable::run); // "old" completes after "new" was issued

        assertEquals(List.of(MADRID), vm.results());
    }

    @Test
    void failedAndEmptySearchesExplainThemselves() {
        var vm = vm(false);

        searcher = _ -> { throw new ConnectException("offline"); };
        vm.search("x y");
        assertEquals(SearchState.FAILED, vm.searchStateProperty().get());
        assertFalse(vm.searchMessageProperty().get().isBlank());

        searcher = _ -> List.of();
        vm.search("nowhere");
        assertEquals("No places found.", vm.searchMessageProperty().get());

        vm.clearSearch();
        assertEquals(SearchState.IDLE, vm.searchStateProperty().get());
        assertTrue(vm.results().isEmpty());
    }

    @Test
    void keyboardNavigationWrapsAround() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);
        vm.add(TOKYO);

        vm.selectIndex(0);
        assertEquals(MADRID, vm.selectedProperty().get());
        vm.selectOffset(-1);
        assertEquals(TOKYO, vm.selectedProperty().get());
        vm.selectOffset(1);
        assertEquals(MADRID, vm.selectedProperty().get());
        vm.selectIndex(8);
        assertEquals(MADRID, vm.selectedProperty().get(), "out of range is ignored");
    }

    @Test
    void refreshSummariesSkipsTheSelectedPlace() {
        var vm = vm(false);
        vm.add(MADRID);
        vm.add(OSLO);
        summaryRequests.clear();

        vm.refreshSummaries();

        assertEquals(List.of(MADRID), summaryRequests);
    }
}
