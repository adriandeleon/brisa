package dev.brisa.ui.forecast;

import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.ui.TemperatureLabel;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import dev.brisa.util.Messages;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/// macOS-style 10-day list: day, icon, rain chance, low, range bar, high.
/// All bars share one scale so the week's temperature trend is visible at a glance.
final class DailyList extends GridPane {

    private static final int PRECIP_THRESHOLD = 20;
    private static final int LOW_COLUMN = 3;
    private static final int HIGH_COLUMN = 5;
    private static final double TEMP_WIDTH = 40;
    /// Room for "12° 54°F" when a second scale is shown.
    private static final double TWO_TEMPS_WIDTH = 72;

    private Consumer<LocalDate> onSelect = _ -> { };
    private List<LocalDate> dates = List.of();
    private LocalDate selected;

    DailyList() {
        getStyleClass().add("daily-list");
        setFocusTraversable(true);
        setAccessibleText(Messages.get("daily.accessible"));
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            int index = dates.indexOf(selected);
            if (e.getCode() == KeyCode.UP && index > 0) {
                onSelect.accept(dates.get(index - 1));
                e.consume();
            } else if (e.getCode() == KeyCode.DOWN && index >= 0 && index < dates.size() - 1) {
                onSelect.accept(dates.get(index + 1));
                e.consume();
            }
        });
        getColumnConstraints().addAll(
            column(64, HPos.LEFT, false),   // day
            column(32, HPos.CENTER, false), // icon
            column(40, HPos.LEFT, false),   // rain chance
            column(TEMP_WIDTH, HPos.RIGHT, false), // low
            column(60, HPos.CENTER, true),         // bar
            column(TEMP_WIDTH, HPos.RIGHT, false)  // high
        );
    }

    private static ColumnConstraints column(double min, HPos align, boolean grow) {
        var c = new ColumnConstraints();
        c.setMinWidth(min);
        c.setPrefWidth(min);
        c.setHalignment(align);
        c.setHgrow(grow ? Priority.ALWAYS : Priority.NEVER);
        c.setFillWidth(grow);
        return c;
    }

    /// @param today the current date at the place (marks the "Today" row)
    void update(Forecast forecast, LocalDate today, UnitFormatter units, TimeFormats times,
                LocalDate selectedDate, Consumer<LocalDate> onSelect) {
        getChildren().clear();
        double tempWidth = units.hasSecondaryTemperature() ? TWO_TEMPS_WIDTH : TEMP_WIDTH;
        for (int column : new int[]{LOW_COLUMN, HIGH_COLUMN}) {
            getColumnConstraints().get(column).setMinWidth(tempWidth);
            getColumnConstraints().get(column).setPrefWidth(tempWidth);
        }
        this.onSelect = onSelect;
        this.selected = selectedDate;
        var days = forecast.daily();
        this.dates = days.stream().map(DailyForecast::date).toList();
        double scaleMin = days.stream().mapToDouble(DailyForecast::temperatureMin)
            .filter(t -> !Double.isNaN(t)).min().orElse(0);
        double scaleMax = days.stream().mapToDouble(DailyForecast::temperatureMax)
            .filter(t -> !Double.isNaN(t)).max().orElse(0);

        int row = 0;
        for (int i = 0; i < days.size(); i++) {
            var d = days.get(i);
            if (i > 0) {
                var sep = new Separator();
                // Column 0 doesn't fill its width; spanning nodes must opt back in.
                GridPane.setFillWidth(sep, true);
                add(sep, 0, row++, 6, 1);
            }
            boolean isToday = d.date().equals(today);

            // Clickable row background, added first so it sits behind the row's cells.
            var hit = new Region();
            hit.getStyleClass().add("day-row");
            if (d.date().equals(selectedDate)) {
                hit.getStyleClass().add("selected");
            }
            hit.setOnMouseClicked(_ -> {
                requestFocus();
                onSelect.accept(d.date());
            });
            hit.setMaxWidth(Double.MAX_VALUE);
            hit.setMaxHeight(Double.MAX_VALUE);
            // Column 0 doesn't fill its width; without this the background collapses to
            // zero width and the row can neither be seen as selected nor clicked.
            GridPane.setFillWidth(hit, true);
            GridPane.setFillHeight(hit, true);
            add(hit, 0, row, 6, 1);

            var day = new Label(times.dayName(d.date(), today));
            day.getStyleClass().add("day-name");

            var icon = new StackPane(WeatherIcon.node(d.code(), true, 20));
            icon.setAlignment(Pos.CENTER);
            Tooltip.install(icon, new Tooltip(d.code().label()));

            var precip = new Label(d.precipitationProbabilityMax() >= PRECIP_THRESHOLD
                ? units.percent(d.precipitationProbabilityMax()) : "");
            precip.getStyleClass().add("precip-label");

            var low = new TemperatureLabel("low-temp", Pos.BASELINE_RIGHT);
            low.set(units, d.temperatureMin());
            var high = new TemperatureLabel("high-temp", Pos.BASELINE_RIGHT);
            high.set(units, d.temperatureMax());

            var bar = new TempRangeBar();
            bar.set(scaleMin, scaleMax, d.temperatureMin(), d.temperatureMax(),
                isToday ? forecast.current().temperature() : Double.NaN);

            day.setAccessibleText(precip.getText().isEmpty()
                ? Messages.format("daily.day.accessible", day.getText(), d.code().label(), low.text(), high.text())
                : Messages.format("daily.day.accessiblePrecip", day.getText(), d.code().label(), precip.getText(),
                    low.text(), high.text()));
            // Explicit columns: addRow() would append after the row background's span.
            List<Node> cells = List.of(day, icon, precip, low, bar, high);
            for (int column = 0; column < cells.size(); column++) {
                var cell = cells.get(column);
                cell.setMouseTransparent(true); // let clicks reach the row background
                add(cell, column, row);
            }
            row++;
        }
    }
}
