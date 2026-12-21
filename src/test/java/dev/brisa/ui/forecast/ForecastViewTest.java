package dev.brisa.ui.forecast;

import dev.brisa.data.Fixtures;
import dev.brisa.data.OpenMeteoClient;
import dev.brisa.data.WeatherApiException;
import dev.brisa.service.Weather;
import dev.brisa.ui.Fx;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Smoke tests of the forecast screen on the headless platform.
class ForecastViewTest {

    private final List<CompletableFuture<Weather>> requests = new ArrayList<>();
    private ForecastViewModel vm;
    private ForecastView view;
    private Stage stage;

    @BeforeEach
    void show() throws Exception {
        Fx.run(() -> {
            vm = new ForecastViewModel((_, _) -> {
                var future = new CompletableFuture<Weather>();
                requests.add(future);
                return future;
            }, Runnable::run);
            view = new ForecastView(vm, () -> {});
            stage = new Stage();
            stage.setScene(new Scene(view, 900, 600));
            stage.show();
        });
    }

    @AfterEach
    void hide() throws Exception {
        Fx.run(() -> stage.hide());
    }

    private static Weather madrid() throws Exception {
        var forecast = OpenMeteoClient.parse(Fixtures.read("forecast-madrid.json"), Fixtures.MADRID);
        return new Weather(forecast, Optional.empty(), Instant.now(), false);
    }

    /// The one visible state pane: welcome, loading, error or the forecast itself.
    private List<Node> visibleStates() {
        return view.getChildren().stream().filter(Node::isVisible).toList();
    }

    private ScrollPane scroll() {
        return (ScrollPane) view.lookup(".forecast-scroll");
    }

    @Test
    void walksThroughWelcomeLoadingErrorAndForecast() throws Exception {
        Fx.run(() -> {
            assertEquals(1, visibleStates().size());
            assertTrue(visibleStates().getFirst().lookup(".state-icon") != null, "welcome");

            vm.load(Fixtures.MADRID, false);
            assertEquals(1, visibleStates().size());
            assertTrue(visibleStates().getFirst().lookup(".progress-indicator") != null, "loading");

            requests.getFirst().completeExceptionally(new WeatherApiException("down"));
            assertTrue(view.lookupAll(".label").stream()
                .anyMatch(n -> n.isVisible() && n.getParent().isVisible()
                    && "Couldn't load the weather".equals(((javafx.scene.control.Label) n).getText())));

            vm.refresh();
            requests.get(1).complete(madrid());
            assertEquals(List.of(scroll()), visibleStates());
        });
    }

    @Test
    void skyStopsWhileTheHeroIsScrolledAway() throws Exception {
        Fx.run(() -> {
            vm.load(Fixtures.MADRID, false);
            requests.getFirst().complete(madrid());
            view.applyCss();
            view.layout();
            assertTrue(view.isSkyAnimating());

            scroll().setVvalue(1);
            assertFalse(view.isSkyAnimating(), "hero out of view");

            scroll().setVvalue(0);
            assertTrue(view.isSkyAnimating());

            vm.reduceMotionProperty().set(true);
            assertFalse(view.isSkyAnimating(), "reduce motion");
        });
    }

    @Test
    void aRefreshRebuildsOnceAndAFailedOneOnlyTouchesTheStatus() throws Exception {
        Fx.run(() -> {
            vm.load(Fixtures.MADRID, false);
            requests.getFirst().complete(madrid());
            int before = view.renders();

            vm.refresh();
            requests.get(1).complete(madrid());
            assertEquals(before + 1, view.renders(), "loading on, loading off and new data: one rebuild");

            vm.refresh();
            requests.get(2).completeExceptionally(new WeatherApiException("down"));
            assertEquals(before + 1, view.renders(), "a failed refresh keeps the forecast as it is");
            assertEquals(List.of(scroll()), visibleStates());
            var status = (javafx.scene.control.Label) view.lookup(".hero-status");
            assertTrue(status.getText().startsWith(
                dev.brisa.util.Messages.format("hero.status.refreshFailed", "").strip()), status.getText());
        });
    }

    private List<String> tileTitles() {
        return view.lookupAll(".tile-title").stream()
            .map(n -> ((javafx.scene.control.Label) n).getText())
            .toList();
    }

    @Test
    void hiddenTilesAndTheDayDetailCanBeSwitchedOff() throws Exception {
        Fx.run(() -> {
            vm.load(Fixtures.MADRID, false);
            requests.getFirst().complete(madrid());
            var all = tileTitles();
            assertTrue(all.size() >= 8, all.toString());

            vm.hiddenTilesProperty().set(java.util.Set.of(DetailTile.UV, DetailTile.PRESSURE));
            var shown = tileTitles();
            assertEquals(all.size() - 2, shown.size());
            assertFalse(shown.contains(DetailTile.UV.label().toUpperCase(java.util.Locale.getDefault(
                java.util.Locale.Category.DISPLAY))), shown.toString());

            var grid = view.lookup(".tile-grid");
            vm.hiddenTilesProperty().set(java.util.Set.of(DetailTile.values()));
            assertTrue(tileTitles().isEmpty());
            assertFalse(grid.isManaged(), "no empty column next to the 10-day list");

            var detail = view.lookup(".day-detail");
            assertTrue(detail.isVisible());
            vm.showDayDetailProperty().set(false);
            assertFalse(detail.isVisible());
            assertFalse(detail.isManaged());
        });
    }

    @Test
    void skyStopsWhileMinimized() throws Exception {
        Fx.run(() -> {
            vm.load(Fixtures.MADRID, false);
            requests.getFirst().complete(madrid());
            assertTrue(view.isSkyAnimating());
            stage.setIconified(true);
            assertFalse(view.isSkyAnimating());
            stage.setIconified(false);
            assertTrue(view.isSkyAnimating());
        });
    }
}
