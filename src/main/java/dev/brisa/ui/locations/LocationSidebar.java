package dev.brisa.ui.locations;

import atlantafx.base.controls.CustomTextField;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import dev.brisa.domain.Location;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.util.Messages;
import javafx.animation.PauseTransition;
import javafx.beans.InvalidationListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Objects;

/// Sidebar with place search and the saved-places list (macOS-style cards).
///
/// Typing in the search field swaps the saved list for search results.
/// Keyboard: ↓ moves into results, Enter picks, Esc clears; in the saved list,
/// Delete removes and Alt+↑/↓ reorders.
public final class LocationSidebar extends VBox {

    private static final Duration SEARCH_DELAY = Duration.millis(300);

    private final LocationsViewModel vm;
    private final CustomTextField search = new CustomTextField();
    private final ListView<Location> places = new ListView<>();
    private final ListView<Location> results = new ListView<>();
    private boolean syncingSelection;

    public LocationSidebar(LocationsViewModel vm, ObservableValue<UnitFormatter> units) {
        this.vm = Objects.requireNonNull(vm);
        getStyleClass().add("location-sidebar");

        // ---- search field ----
        search.setPromptText(Messages.get("sidebar.search.prompt"));
        search.setLeft(new FontIcon(Feather.SEARCH));
        search.getStyleClass().add(Styles.ROUNDED);
        var clear = new Button(null, new FontIcon(Feather.X));
        clear.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT, Styles.ROUNDED, "clear-search");
        clear.setCursor(Cursor.DEFAULT);
        clear.setFocusTraversable(false);
        clear.setOnAction(_ -> search.clear());
        clear.visibleProperty().bind(search.textProperty().isNotEmpty());
        search.setRight(clear);

        var debounce = new PauseTransition(SEARCH_DELAY);
        debounce.setOnFinished(_ -> vm.search(search.getText()));
        search.textProperty().addListener((_, _, text) -> {
            if (text.isBlank()) {
                debounce.stop();
                vm.clearSearch();
            } else {
                debounce.playFromStart();
            }
        });
        search.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {
                case ENTER -> {
                    if (debounce.getStatus() == PauseTransition.Status.RUNNING) {
                        debounce.stop();
                        vm.search(search.getText());
                    } else if (!vm.results().isEmpty()) {
                        choose(vm.results().getFirst());
                    }
                    e.consume();
                }
                case DOWN -> {
                    if (!vm.results().isEmpty()) {
                        results.requestFocus();
                        results.getSelectionModel().selectFirst();
                        e.consume();
                    }
                }
                case ESCAPE -> {
                    search.clear();
                    e.consume();
                }
                default -> { }
            }
        });

        // ---- saved places ----
        places.getStyleClass().addAll(Tweaks.EDGE_TO_EDGE, "places");
        places.setItems(vm.saved());
        places.setCellFactory(_ -> new PlaceCell(vm, units));
        var emptyTitle = new Label(Messages.get("sidebar.empty.title"));
        emptyTitle.getStyleClass().add(Styles.TEXT_BOLD);
        var emptyHint = new Label(Messages.get("sidebar.empty.hint"));
        emptyHint.getStyleClass().add(Styles.TEXT_MUTED);
        emptyHint.setWrapText(true);
        emptyHint.setTextAlignment(TextAlignment.CENTER);
        var empty = new VBox(emptyTitle, emptyHint);
        empty.getStyleClass().add("places-empty");
        places.setPlaceholder(empty);

        places.getSelectionModel().selectedItemProperty().addListener((_, _, location) -> {
            if (!syncingSelection && location != null) {
                vm.select(location);
            }
        });
        vm.selectedProperty().addListener((_, _, location) -> syncSelection(location));
        vm.saved().addListener((InvalidationListener) _ ->
            syncSelection(vm.selectedProperty().get()));
        vm.summaries().addListener((InvalidationListener) _ -> places.refresh());
        units.addListener((_, _, _) -> places.refresh());
        places.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            var selected = places.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            int index = places.getSelectionModel().getSelectedIndex();
            if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                vm.remove(selected);
                e.consume();
            } else if (e.isAltDown() && e.getCode() == KeyCode.UP) {
                vm.move(index, index - 1);
                e.consume();
            } else if (e.isAltDown() && e.getCode() == KeyCode.DOWN) {
                vm.move(index, index + 1);
                e.consume();
            }
        });

        // ---- search results ----
        results.getStyleClass().addAll(Tweaks.EDGE_TO_EDGE, "search-results");
        results.setItems(vm.results());
        results.setCellFactory(_ -> new SearchResultCell(vm));
        var status = new Label();
        status.getStyleClass().addAll(Styles.TEXT_MUTED, "search-status");
        status.textProperty().bind(vm.searchMessageProperty());
        results.setPlaceholder(status);
        results.setOnMouseClicked(e -> {
            var picked = results.getSelectionModel().getSelectedItem();
            if (e.getButton() == MouseButton.PRIMARY && picked != null) {
                choose(picked);
            }
        });
        results.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && results.getSelectionModel().getSelectedItem() != null) {
                choose(results.getSelectionModel().getSelectedItem());
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                search.clear();
                search.requestFocus();
                e.consume();
            } else if (e.getCode() == KeyCode.UP && results.getSelectionModel().getSelectedIndex() <= 0) {
                search.requestFocus();
                e.consume();
            }
        });

        var searching = search.textProperty().isNotEmpty();
        places.visibleProperty().bind(searching.not());
        results.visibleProperty().bind(searching);

        var lists = new StackPane(places, results);
        VBox.setVgrow(lists, Priority.ALWAYS);
        getChildren().addAll(search, lists);

        syncSelection(vm.selectedProperty().get());
    }

    public void focusSearch() {
        search.requestFocus();
        search.selectAll();
    }

    private void choose(Location location) {
        vm.add(location);
        search.clear();
        places.requestFocus();
    }

    private void syncSelection(Location location) {
        syncingSelection = true;
        try {
            if (location == null) {
                places.getSelectionModel().clearSelection();
            } else {
                places.getSelectionModel().select(location);
                places.scrollTo(location);
            }
        } finally {
            syncingSelection = false;
        }
    }
}
