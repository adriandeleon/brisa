package dev.brisa.ui.forecast;

import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;

/// macOS-style 10-day list: day, icon, rain chance, low, range bar, high.
/// All bars share one scale so the week's temperature trend is visible at a glance.
final class DailyList extends GridPane {

    private static final int PRECIP_THRESHOLD = 20;

    DailyList() {
        getStyleClass().add("daily-list");
        getColumnConstraints().addAll(
            column(64, HPos.LEFT, false),   // day
            column(32, HPos.CENTER, false), // icon
            column(40, HPos.LEFT, false),   // rain chance
            column(40, HPos.RIGHT, false),  // low
            column(60, HPos.CENTER, true),  // bar
            column(40, HPos.RIGHT, false)   // high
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

    void update(Forecast forecast, UnitFormatter units, TimeFormats times) {
        getChildren().clear();
        var days = forecast.daily();
        double scaleMin = days.stream().mapToDouble(DailyForecast::temperatureMin)
            .filter(t -> !Double.isNaN(t)).min().orElse(0);
        double scaleMax = days.stream().mapToDouble(DailyForecast::temperatureMax)
            .filter(t -> !Double.isNaN(t)).max().orElse(0);
        var today = forecast.current().time().toLocalDate();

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

            var day = new Label(times.dayName(d.date(), today));
            day.getStyleClass().add("day-name");

            var icon = new StackPane(WeatherIcon.node(d.code(), true, 20));
            icon.setAlignment(Pos.CENTER);
            Tooltip.install(icon, new Tooltip(d.code().label()));

            var precip = new Label(d.precipitationProbabilityMax() >= PRECIP_THRESHOLD
                ? units.percent(d.precipitationProbabilityMax()) : "");
            precip.getStyleClass().add("precip-label");

            var low = new Label(units.temperature(d.temperatureMin()));
            low.getStyleClass().add("low-temp");
            var high = new Label(units.temperature(d.temperatureMax()));
            high.getStyleClass().add("high-temp");

            var bar = new TempRangeBar();
            bar.set(scaleMin, scaleMax, d.temperatureMin(), d.temperatureMax(),
                isToday ? forecast.current().temperature() : Double.NaN);

            day.setAccessibleText(day.getText() + ": " + d.code().label()
                + (precip.getText().isEmpty() ? "" : ", " + precip.getText() + " chance of precipitation")
                + ", low " + low.getText() + ", high " + high.getText());
            addRow(row++, day, icon, precip, low, bar, high);
        }
    }
}
