package dev.brisa.ui.forecast;

import atlantafx.base.theme.Styles;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.service.Weather;
import dev.brisa.ui.Segmented;
import dev.brisa.ui.TimeFormats;
import dev.brisa.ui.WeatherIcon;
import dev.brisa.util.Messages;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/// Windows Weather-style detail for one day: a header, metric tabs, a one-line
/// summary and an hourly chart. The chosen metric is kept when the day changes.
final class DayDetailPane extends VBox {

    private final ObjectProperty<DayMetric> metric = new SimpleObjectProperty<>(DayMetric.TEMPERATURE);

    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final StackPane icon = new StackPane();
    private final Label summary = new Label();
    private final HourChart chart = new HourChart();

    private Weather weather;
    private LocalDate date;
    private UnitFormatter units;
    private TimeFormats times;

    DayDetailPane() {
        getStyleClass().addAll("section", "day-detail");

        title.getStyleClass().add(Styles.TITLE_4);
        subtitle.getStyleClass().add(Styles.TEXT_MUTED);
        var heading = new VBox(title, subtitle);
        HBox.setHgrow(heading, Priority.ALWAYS);
        var header = new HBox(icon, heading);
        header.getStyleClass().add("day-detail-header");
        header.setAlignment(Pos.CENTER_LEFT);

        var tabs = Segmented.of(DayMetric.values(), DayMetric::label, metric);
        tabs.getStyleClass().add("metric-tabs");
        // Six tabs don't fit narrow windows; let them scroll sideways instead of clipping.
        var tabScroll = new ScrollPane(tabs);
        tabScroll.getStyleClass().add("metric-tab-scroll");
        tabScroll.setFitToHeight(true);
        tabScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        tabScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        summary.getStyleClass().add("day-detail-summary");
        summary.setWrapText(true);

        getChildren().addAll(header, tabScroll, summary, chart);
        metric.addListener((_, _, _) -> refreshChart());
    }

    void update(Weather weather, LocalDate date, UnitFormatter units, TimeFormats times) {
        this.weather = weather;
        this.date = date;
        this.units = units;
        this.times = times;

        Forecast forecast = weather.forecast();
        var today = forecast.current().time().toLocalDate();
        var day = forecast.daily().stream().filter(d -> d.date().equals(date)).findFirst();

        String dateText = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
            .withLocale(Locale.getDefault(Locale.Category.FORMAT)).format(date);
        title.setText(date.equals(today) ? Messages.format("detail.today", dateText) : dateText);
        subtitle.setText(day.map(d -> {
            String high = units.temperatures(d.temperatureMax());
            String low = units.temperatures(d.temperatureMin());
            return d.sunrise().isPresent() && d.sunset().isPresent()
                ? Messages.format("detail.subtitleSun", d.code().label(), high, low,
                    times.time(d.sunrise().get()), times.time(d.sunset().get()))
                : Messages.format("detail.subtitle", d.code().label(), high, low);
        }).orElse(""));
        icon.getChildren().setAll(day.map(d -> WeatherIcon.node(d.code(), true, 28)).stream().toList());
        refreshChart();
    }

    private void refreshChart() {
        if (weather == null) {
            return;
        }
        var model = DayChartModel.build(metric.get(), weather.forecast(), weather.airQuality(), date, units, times);
        summary.setText(model.summary());
        chart.setModel(model);
    }
}
