package dev.brisa.ui.forecast;

import dev.brisa.data.WeatherApiException;
import dev.brisa.domain.CurrentConditions;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.Location;
import dev.brisa.domain.WeatherCode;
import dev.brisa.service.Weather;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastViewModelTest {

    static final Location OSLO = new Location(3143244, "Oslo", "Oslo", "Norway", "NO",
        59.91, 10.75, ZoneId.of("Europe/Oslo"));
    static final Location TOKYO = new Location(1850147, "Tokyo", "Tokyo", "Japan", "JP",
        35.69, 139.69, ZoneId.of("Asia/Tokyo"));

    /// One pending future per load call, completed by the test in any order.
    record Request(Location location, boolean forceRefresh, CompletableFuture<Weather> result) {}

    private final List<Request> requests = new ArrayList<>();
    // Runs "UI thread" work inline: completing a future applies its result immediately.
    private final ForecastViewModel vm = new ForecastViewModel((location, force) -> {
        var future = new CompletableFuture<Weather>();
        requests.add(new Request(location, force, future));
        return future;
    }, Runnable::run);

    static Weather weather(Location location) {
        var current = new CurrentConditions(LocalDateTime.of(2026, 12, 18, 10, 0), WeatherCode.of(0), true,
            1, 1, 0, 80, 0, 0, 1013, 5, 180, 10, 1, 10_000);
        return new Weather(new Forecast(location, location.zone(), current, List.of(), List.of()),
            Optional.empty(), Instant.EPOCH, false);
    }

    @Test
    void slowResponseForPreviousPlaceIsIgnored() {
        vm.load(OSLO, false);
        vm.load(TOKYO, false);

        var tokyo = weather(TOKYO);
        requests.get(1).result().complete(tokyo);
        requests.get(0).result().complete(weather(OSLO)); // arrives late

        assertSame(tokyo, vm.weatherProperty().get());
        assertEquals(TOKYO, vm.locationProperty().get());
        assertFalse(vm.loadingProperty().get());
    }

    @Test
    void lateFailureForPreviousPlaceIsIgnored() {
        vm.load(OSLO, false);
        vm.load(TOKYO, false);

        requests.get(0).result().completeExceptionally(new WeatherApiException("Weather service error: down"));

        assertNull(vm.errorProperty().get());
        assertTrue(vm.loadingProperty().get(), "Tokyo is still loading");
    }

    @Test
    void responseAfterClearIsIgnored() {
        vm.load(OSLO, false);
        vm.clear();

        requests.getFirst().result().complete(weather(OSLO));

        assertNull(vm.weatherProperty().get());
        assertNull(vm.locationProperty().get());
    }

    @Test
    void refreshIsSkippedWhileLoading() {
        vm.load(OSLO, false);
        vm.refresh();
        assertEquals(1, requests.size());

        requests.getFirst().result().complete(weather(OSLO));
        vm.refresh();

        assertEquals(2, requests.size());
        assertTrue(requests.get(1).forceRefresh());
    }

    @Test
    void failureIsDescribed() {
        vm.load(OSLO, false);
        requests.getFirst().result().completeExceptionally(new WeatherApiException("Weather service error: down"));

        assertEquals("The weather service is having trouble. Try again in a few minutes.", vm.errorProperty().get());
        assertFalse(vm.loadingProperty().get());
    }
}
