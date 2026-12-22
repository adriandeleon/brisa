package dev.brisa.ui.forecast;

import atlantafx.base.theme.Styles;
import dev.brisa.domain.Location;
import dev.brisa.util.Messages;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.Observable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/// The main forecast screen: hero, hourly strip, 10-day list and condition tiles,
/// plus loading and error states for when there is nothing to show yet.
public final class ForecastView extends StackPane {

    private static final double TWO_COLUMN_BREAKPOINT = 860;
    private static final Duration FADE = Duration.millis(220);

    private final ForecastViewModel vm;
    private Location lastRendered;

    private final HeroPane hero = new HeroPane();
    private final HourlyStrip hourly = new HourlyStrip();
    private final DailyList daily = new DailyList();
    private final TileGrid tiles = new TileGrid();
    private final DayDetailPane detail = new DayDetailPane();

    private final ScrollPane scroll;
    private final VBox loadingState;
    private final VBox errorState;
    private final VBox welcomeState;
    private final Label errorDetail = new Label();
    /// The one scroll animation, so choosing days quickly doesn't stack animations.
    private Timeline scrollAnimation;
    private int renders;

    /// @param onAddPlace invoked by the welcome screen's "Search for a city" button
    public ForecastView(ForecastViewModel vm, Runnable onAddPlace) {
        this.vm = Objects.requireNonNull(vm);
        getStyleClass().add("forecast-view");
        getStylesheets().add(Objects.requireNonNull(
            ForecastView.class.getResource("forecast.css")).toExternalForm());

        // Each optional section leaves the layout entirely when switched off in Preferences.
        showWhen(tiles, vm.detailTilesProperty());
        showWhen(detail, vm.dayDetailProperty());
        var row = new ResponsiveRow(section(Messages.get("forecast.section.daily"), Feather.CALENDAR, daily), tiles,
            TWO_COLUMN_BREAKPOINT, 50);
        var content = new VBox(hero, section(Messages.get("forecast.section.hourly"), Feather.CLOCK, hourly), row, detail);
        content.getStyleClass().add("forecast-content");

        scroll = new ScrollPane(content);
        scroll.getStyleClass().add("forecast-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        var spinner = new ProgressIndicator();
        spinner.setMaxSize(48, 48);
        var loadingLabel = new Label(Messages.get("forecast.loading"));
        loadingLabel.getStyleClass().add(Styles.TEXT_MUTED);
        loadingState = centered(spinner, loadingLabel);

        var errorIcon = new FontIcon(Feather.CLOUD_OFF);
        errorIcon.getStyleClass().add("state-icon");
        var errorTitle = new Label(Messages.get("forecast.error.title"));
        errorTitle.getStyleClass().add(Styles.TITLE_3);
        errorDetail.getStyleClass().add(Styles.TEXT_MUTED);
        errorDetail.setWrapText(true);
        var retry = new Button(Messages.get("forecast.error.retry"));
        retry.getStyleClass().add(Styles.ACCENT);
        retry.setOnAction(_ -> vm.refresh());
        errorState = centered(errorIcon, errorTitle, errorDetail, retry);

        var welcomeIcon = new FontIcon(Feather.MAP_PIN);
        welcomeIcon.getStyleClass().add("state-icon");
        var welcomeTitle = new Label(Messages.get("forecast.welcome.title"));
        welcomeTitle.getStyleClass().add(Styles.TITLE_3);
        var welcomeText = new Label(Messages.get("forecast.welcome.text"));
        welcomeText.getStyleClass().add(Styles.TEXT_MUTED);
        welcomeText.setWrapText(true);
        welcomeText.setTextAlignment(TextAlignment.CENTER);
        var searchButton = new Button(Messages.get("forecast.welcome.search"), new FontIcon(Feather.SEARCH));
        searchButton.getStyleClass().add(Styles.ACCENT);
        searchButton.setOnAction(_ -> onAddPlace.run());
        welcomeState = centered(welcomeIcon, welcomeTitle, welcomeText, searchButton);

        getChildren().addAll(scroll, loadingState, errorState, welcomeState);

        // Rebuild the forecast only when what it shows changes. Loading and the place only
        // switch between the state panes, and an error only changes the hero's status line,
        // so a refresh rebuilds once (when its data arrives) rather than on every step.
        vm.weatherProperty().addListener((_, _, _) -> render());
        vm.formatterProperty().addListener((_, _, _) -> render());
        vm.timeFormatsProperty().addListener((_, _, _) -> render());
        vm.errorProperty().addListener((_, _, _) -> {
            showState();
            updateHero();
        });
        vm.loadingProperty().addListener((_, _, _) -> showState());
        vm.locationProperty().addListener((_, _, _) -> showState());
        vm.selectedDateProperty().addListener((_, _, _) -> renderDay());
        vm.reduceMotionProperty().addListener((_, _, reduce) -> hero.setAnimated(!reduce));
        hero.setAnimated(!vm.reduceMotionProperty().get());

        // The sky animates only while some of the hero is inside the viewport.
        for (Observable o : new Observable[]{scroll.vvalueProperty(), scroll.viewportBoundsProperty(),
            scroll.visibleProperty(), hero.boundsInParentProperty(), content.boundsInLocalProperty()}) {
            o.addListener(_ -> updateHeroInView());
        }
        render();
    }

    /// How many times the forecast has been rebuilt (for tests).
    int renders() {
        return renders;
    }

    /// Whether the hero's sky is animating (for tests).
    boolean isSkyAnimating() {
        return hero.isSkyAnimating();
    }

    private void updateHeroInView() {
        if (!scroll.isVisible()) {
            hero.setInView(false);
            return;
        }
        double range = scroll.getContent().getBoundsInLocal().getHeight() - scroll.getViewportBounds().getHeight();
        double top = Math.max(0, range) * scroll.getVvalue();
        hero.setInView(hero.getBoundsInParent().getMaxY() > top);
    }

    /// Shows the forecast or the welcome, loading or error pane. Returns whether there is data.
    private boolean showState() {
        boolean hasData = vm.weatherProperty().get() != null;
        boolean noPlace = vm.locationProperty().get() == null;
        boolean failed = vm.errorProperty().get() != null;

        scroll.setVisible(hasData);
        welcomeState.setVisible(!hasData && noPlace);
        loadingState.setVisible(!hasData && !noPlace && !failed);
        errorState.setVisible(!hasData && !noPlace && failed);
        errorDetail.setText(Objects.requireNonNullElse(vm.errorProperty().get(), ""));
        return hasData;
    }

    private void updateHero() {
        var weather = vm.weatherProperty().get();
        if (weather != null) {
            hero.update(weather, vm.errorProperty().get(), vm.formatterProperty().get(), vm.timeFormatsProperty().get());
        }
    }

    private void render() {
        renders++;
        if (!showState()) {
            return;
        }
        var weather = vm.weatherProperty().get();
        var units = vm.formatterProperty().get();
        var times = vm.timeFormatsProperty().get();
        var forecast = weather.forecast();
        updateHero();
        // Anchor on the wall clock at the place, not on when the data was fetched: cached
        // (possibly stale) data still covers the hours that matter now.
        var now = LocalDateTime.now(forecast.zone());
        hourly.update(forecast.hourlyFrom(now, HourlyStrip.HOURS), now, units, times);
        renderDay();
        tiles.update(weather, now, units, times);

        // On switching places (not on refreshes or setting changes): start the hourly
        // strip at the first hour and fade in.
        var place = forecast.location();
        boolean placeChanged = !place.equals(lastRendered);
        if (placeChanged) {
            hourly.scrollToStart();
        }
        if (placeChanged && !vm.reduceMotionProperty().get()) {
            var fade = new FadeTransition(FADE, scroll.getContent());
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.play();
        }
        lastRendered = place;
    }

    /// Re-renders only the parts that depend on the selected day, so choosing a day
    /// doesn't reset the hourly strip's scroll position.
    private void renderDay() {
        var weather = vm.weatherProperty().get();
        var date = vm.selectedDateProperty().get();
        if (weather == null || date == null) {
            return;
        }
        var units = vm.formatterProperty().get();
        var times = vm.timeFormatsProperty().get();
        var today = LocalDate.now(weather.forecast().zone());
        daily.update(weather.forecast(), today, units, times, date, this::chooseDay);
        detail.update(weather, date, units, times);
    }

    private static void showWhen(Node node, javafx.beans.value.ObservableBooleanValue shown) {
        node.visibleProperty().bind(shown);
        node.managedProperty().bind(shown);
    }

    private void chooseDay(LocalDate date) {
        boolean changed = !date.equals(vm.selectedDateProperty().get());
        vm.selectedDateProperty().set(date);
        if (changed && detail.isVisible()) {
            revealDetail();
        }
    }

    /// Scrolls just enough to bring the whole day-detail section into view.
    private void revealDetail() {
        // Lay out the new day's detail now, so its bounds are final before measuring.
        scroll.applyCss();
        scroll.layout();
        var content = scroll.getContent();
        double contentHeight = content.getBoundsInLocal().getHeight();
        double viewport = scroll.getViewportBounds().getHeight();
        double range = contentHeight - viewport;
        if (range <= 0) {
            return;
        }
        var bounds = detail.getBoundsInParent();
        double top = scroll.getVvalue() * range;
        if (bounds.getMinY() >= top && bounds.getMaxY() <= top + viewport) {
            return; // already fully visible
        }
        double target = Math.clamp(bounds.getMaxY() + 20 - viewport, 0, range);
        if (scrollAnimation != null) {
            scrollAnimation.stop();
        }
        var animate = !vm.reduceMotionProperty().get();
        if (animate) {
            scrollAnimation = new Timeline(new KeyFrame(Duration.millis(260),
                new KeyValue(scroll.vvalueProperty(), target / range, Interpolator.EASE_BOTH)));
            scrollAnimation.play();
        } else {
            scroll.setVvalue(target / range);
        }
    }

    private static VBox section(String title, Ikon ikon, Node body) {
        var icon = new FontIcon(ikon);
        icon.getStyleClass().add("section-icon");
        var heading = new Label(title.toUpperCase(Locale.getDefault(Locale.Category.DISPLAY)));
        heading.getStyleClass().addAll(Styles.TEXT_SMALL, "section-title");
        var header = new HBox(icon, heading);
        header.getStyleClass().add("section-header");
        var box = new VBox(header, body);
        box.getStyleClass().add("section");
        return box;
    }

    private static VBox centered(Node... nodes) {
        var box = new VBox(nodes);
        box.getStyleClass().add("state");
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(360);
        return box;
    }
}
