package dev.brisa.ui.forecast;

import dev.brisa.domain.AirQuality;
import dev.brisa.domain.AqiCategory;
import dev.brisa.domain.Compass;
import dev.brisa.domain.DailyForecast;
import dev.brisa.domain.Forecast;
import dev.brisa.domain.HourlyForecast;
import dev.brisa.domain.UnitFormatter;
import dev.brisa.ui.TimeFormats;
import dev.brisa.util.Messages;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;

/// Everything an [HourChart] draws for one metric on one day, already in display
/// units. Pure data so it can be built and tested without the JavaFX toolkit.
///
/// @param hours      x positions (one per hour); empty if there is no data for the day
/// @param primary    main series, `NaN` for gaps
/// @param secondary  optional dashed comparison series (e.g. feels-like), else null
/// @param barClasses optional per-bar style class (UV/AQI levels), else null
/// @param directions optional wind bearings to draw as arrows, else null
/// @param tooltips   one hover text per hour
/// @param nowIndex   index of the current hour if the day is today, else -1
record DayChartModel(
    DayMetric metric,
    Kind kind,
    List<LocalDateTime> hours,
    double[] primary,
    double[] secondary,
    String[] barClasses,
    double[] directions,
    double[] ticks,
    DoubleFunction<String> axisFormat,
    List<String> tooltips,
    String summary,
    int nowIndex
) {

    enum Kind { LINE, BARS }

    double min() {
        return ticks[0];
    }

    double max() {
        return ticks[ticks.length - 1];
    }

    boolean isEmpty() {
        return hours.isEmpty();
    }

    static DayChartModel build(DayMetric metric, Forecast forecast, Optional<AirQuality> airQuality,
                               LocalDate date, UnitFormatter units, TimeFormats times) {
        var hours = forecast.hourlyOn(date);
        var day = forecast.daily().stream().filter(d -> d.date().equals(date)).findFirst();
        var now = forecast.current().time();
        return switch (metric) {
            case TEMPERATURE -> temperature(hours, day, now, units, times);
            case PRECIPITATION -> precipitation(hours, day, now, units, times);
            case WIND -> wind(hours, day, now, units, times);
            case HUMIDITY -> humidity(hours, now, units, times);
            case UV -> uv(hours, day, now, units, times);
            case AIR_QUALITY -> airQuality(airQuality, date, now, units, times);
        };
    }

    // ---- metrics -------------------------------------------------------------

    private static DayChartModel temperature(List<HourlyForecast> hours, Optional<DailyForecast> day,
                                             LocalDateTime now, UnitFormatter units, TimeFormats times) {
        var system = units.units();
        double[] temp = map(hours, h -> system.temperature(h.temperature()));
        double[] feels = map(hours, h -> system.temperature(h.apparentTemperature()));
        var ticks = niceTicks(Math.min(min(temp), min(feels)), Math.max(max(temp), max(feels)), 4);
        var tips = tooltips(hours, times, h -> Messages.format("chart.temperature.tip",
            units.temperature(h.temperature()), units.temperature(h.apparentTemperature())));

        // One pattern per combination, so a translation can phrase the whole summary.
        String summary;
        if (day.isPresent() && !hours.isEmpty()) {
            summary = Messages.format("chart.temperature.summary",
                units.temperature(day.get().temperatureMax()), units.temperature(day.get().temperatureMin()),
                degrees(min(feels)), degrees(max(feels)));
        } else if (day.isPresent()) {
            summary = Messages.format("chart.temperature.highLow",
                units.temperature(day.get().temperatureMax()), units.temperature(day.get().temperatureMin()));
        } else if (!hours.isEmpty()) {
            summary = Messages.format("chart.temperature.feels", degrees(min(feels)), degrees(max(feels)));
        } else {
            summary = "";
        }
        return new DayChartModel(DayMetric.TEMPERATURE, Kind.LINE, times(hours), temp, feels, null, null,
            ticks, DayChartModel::degrees, tips, summary, nowIndex(hours, now));
    }

    private static DayChartModel precipitation(List<HourlyForecast> hours, Optional<DailyForecast> day,
                                               LocalDateTime now, UnitFormatter units, TimeFormats times) {
        double[] chance = map(hours, HourlyForecast::precipitationProbability);
        var tips = tooltips(hours, times, h -> Messages.format("chart.precipitation.tip",
            units.percent(h.precipitationProbability()), units.precipitation(h.precipitation())));
        String summary = day.map(d -> Double.isNaN(d.precipitationProbabilityMax()) ? ""
                : Messages.format("chart.precipitation.summary",
                    units.percent(d.precipitationProbabilityMax()), units.precipitation(d.precipitationSum())))
            .orElse("");
        return new DayChartModel(DayMetric.PRECIPITATION, Kind.BARS, times(hours), chance, null, null, null,
            new double[]{0, 25, 50, 75, 100}, v -> Math.round(v) + "%", tips, summary, nowIndex(hours, now));
    }

    private static DayChartModel wind(List<HourlyForecast> hours, Optional<DailyForecast> day,
                                      LocalDateTime now, UnitFormatter units, TimeFormats times) {
        var system = units.units();
        double[] speed = map(hours, h -> system.speed(h.windSpeed()));
        double[] bearing = map(hours, HourlyForecast::windDirection);
        var ticks = niceTicks(0, Math.max(max(speed), 1), 4);
        var tips = tooltips(hours, times, h -> Double.isNaN(h.windDirection()) ? units.speed(h.windSpeed())
            : Messages.format("chart.wind.tipFrom", units.speed(h.windSpeed()), Compass.point(h.windDirection())));
        String summary = day.map(d -> Double.isNaN(d.windDirectionDominant())
                ? Messages.format("chart.wind.summary", units.speed(d.windSpeedMax()), units.speed(d.windGustsMax()))
                : Messages.format("chart.wind.summaryFrom", units.speed(d.windSpeedMax()), units.speed(d.windGustsMax()),
                    Compass.point(d.windDirectionDominant())))
            .orElse("");
        // Unit on the top tick only, so axis labels stay narrow.
        String unit = system.speedUnit();
        double top = ticks[ticks.length - 1];
        return new DayChartModel(DayMetric.WIND, Kind.LINE, times(hours), speed, null, null, bearing,
            ticks, v -> v == top ? units.whole(v) + " " + unit : units.whole(v),
            tips, summary, nowIndex(hours, now));
    }

    private static DayChartModel humidity(List<HourlyForecast> hours, LocalDateTime now,
                                          UnitFormatter units, TimeFormats times) {
        double[] humidity = map(hours, HourlyForecast::humidity);
        var tips = tooltips(hours, times, h -> Messages.format("chart.humidity.tip", units.percent(h.humidity())));
        double avg = Arrays.stream(humidity).filter(v -> !Double.isNaN(v)).average().orElse(Double.NaN);
        String summary = Double.isNaN(avg) ? "" : Messages.format("chart.humidity.summary", units.percent(avg));
        return new DayChartModel(DayMetric.HUMIDITY, Kind.LINE, times(hours), humidity, null, null, null,
            new double[]{0, 25, 50, 75, 100}, v -> Math.round(v) + "%", tips, summary, nowIndex(hours, now));
    }

    private static DayChartModel uv(List<HourlyForecast> hours, Optional<DailyForecast> day,
                                    LocalDateTime now, UnitFormatter units, TimeFormats times) {
        double[] uv = map(hours, HourlyForecast::uvIndex);
        String[] classes = Arrays.stream(uv).mapToObj(DayChartModel::uvClass).toArray(String[]::new);
        var ticks = niceTicks(0, Math.max(max(uv), 3), 4);
        var tips = tooltips(hours, times, h -> Double.isNaN(h.uvIndex()) ? UnitFormatter.MISSING
            : Messages.format("chart.uv.tip", units.whole(h.uvIndex()), TileGrid.uvLevel(h.uvIndex())));

        int peak = argMax(uv);
        String summary = peak < 0 ? ""
            : uv[peak] >= 1
                ? Messages.format("chart.uv.peakAround", units.whole(uv[peak]), TileGrid.uvLevel(uv[peak]),
                    times.hour(hours.get(peak).time()))
                : Messages.format("chart.uv.peak", units.whole(uv[peak]), TileGrid.uvLevel(uv[peak]));
        if (day.isPresent() && summary.isEmpty()) {
            summary = Messages.get("chart.uv.unavailable");
        }
        return new DayChartModel(DayMetric.UV, Kind.BARS, times(hours), uv, null, classes, null,
            ticks, v -> units.whole(v), tips, summary, nowIndex(hours, now));
    }

    private static DayChartModel airQuality(Optional<AirQuality> airQuality, LocalDate date,
                                            LocalDateTime now, UnitFormatter units, TimeFormats times) {
        var readings = airQuality.map(aq -> aq.hourly().stream()
            .filter(r -> r.time().toLocalDate().equals(date)).toList()).orElse(List.of());
        if (readings.isEmpty() || readings.stream().allMatch(r -> Double.isNaN(r.usAqi()))) {
            return new DayChartModel(DayMetric.AIR_QUALITY, Kind.BARS, List.of(), new double[0], null, null, null,
                new double[]{0, 100}, v -> units.whole(v), List.of(),
                Messages.get("chart.airQuality.unavailable"), -1);
        }
        double[] aqi = readings.stream().mapToDouble(AirQuality.Reading::usAqi).toArray();
        String[] classes = Arrays.stream(aqi).mapToObj(v -> aqiClass(AqiCategory.ofUsAqi(v))).toArray(String[]::new);
        var ticks = niceTicks(0, Math.max(max(aqi), 100), 4);
        var hours = readings.stream().map(AirQuality.Reading::time).toList();
        var tips = new ArrayList<String>();
        for (var r : readings) {
            tips.add(times.hour(r.time()) + "  ·  " + (Double.isNaN(r.usAqi()) ? UnitFormatter.MISSING
                : Messages.format("chart.airQuality.tip", units.whole(r.usAqi()), AqiCategory.ofUsAqi(r.usAqi()).label())));
        }
        int peak = argMax(aqi);
        String summary = Messages.format("chart.airQuality.summary", units.whole(aqi[peak]),
            AqiCategory.ofUsAqi(aqi[peak]).label(), times.hour(hours.get(peak)));
        int nowIdx = -1;
        for (int i = 0; i < hours.size(); i++) {
            if (hours.get(i).getHour() == now.getHour() && hours.get(i).toLocalDate().equals(now.toLocalDate())) {
                nowIdx = i;
            }
        }
        return new DayChartModel(DayMetric.AIR_QUALITY, Kind.BARS, hours, aqi, null, classes, null,
            ticks, v -> units.whole(v), tips, summary, nowIdx);
    }

    // ---- helpers ---------------------------------------------------------------

    static String uvClass(double uv) {
        if (Double.isNaN(uv)) return "level-none";
        long u = Math.round(uv);
        if (u <= 2) return "level-1";
        if (u <= 5) return "level-2";
        if (u <= 7) return "level-3";
        if (u <= 10) return "level-4";
        return "level-5";
    }

    static String aqiClass(AqiCategory category) {
        return switch (category) {
            case GOOD -> "level-1";
            case MODERATE -> "level-2";
            case UNHEALTHY_FOR_SENSITIVE_GROUPS -> "level-3";
            case UNHEALTHY -> "level-4";
            case VERY_UNHEALTHY, HAZARDOUS -> "level-5";
            case UNKNOWN -> "level-none";
        };
    }

    /// "Nice" axis ticks (steps of 1, 2, 2.5 or 5 × 10ⁿ) covering [min, max].
    /// A 2.5 step is only used when it yields whole numbers (25, 250, …), so axes
    /// never show labels like "2.5°".
    static double[] niceTicks(double min, double max, int targetCount) {
        if (Double.isNaN(min) || Double.isNaN(max)) {
            return new double[]{0, 1};
        }
        if (max - min < 1e-9) {
            min -= 1;
            max += 1;
        }
        double raw = (max - min) / targetCount;
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double step = magnitude;
        for (double m : new double[]{1, 2, 2.5, 5, 10}) {
            if (m == 2.5 && magnitude < 10) {
                continue;
            }
            step = m * magnitude;
            if (step >= raw) {
                break;
            }
        }
        double lo = Math.floor(min / step) * step;
        double hi = Math.ceil(max / step) * step;
        int n = (int) Math.round((hi - lo) / step);
        double[] ticks = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            ticks[i] = lo + i * step;
        }
        return ticks;
    }

    private static String degrees(double v) {
        return Double.isNaN(v) ? UnitFormatter.MISSING : Math.round(v) + "°";
    }

    private interface ToDouble { double apply(HourlyForecast h); }

    private static double[] map(List<HourlyForecast> hours, ToDouble f) {
        return hours.stream().mapToDouble(f::apply).toArray();
    }

    private static List<LocalDateTime> times(List<HourlyForecast> hours) {
        return hours.stream().map(HourlyForecast::time).toList();
    }

    private static List<String> tooltips(List<HourlyForecast> hours, TimeFormats times,
                                         java.util.function.Function<HourlyForecast, String> text) {
        return hours.stream().map(h -> times.hour(h.time()) + "  ·  " + text.apply(h)).toList();
    }

    private static int nowIndex(List<HourlyForecast> hours, LocalDateTime now) {
        var cache = new HashMap<LocalDateTime, Integer>();
        for (int i = 0; i < hours.size(); i++) {
            cache.put(hours.get(i).time(), i);
        }
        return cache.getOrDefault(now.withMinute(0).withSecond(0).withNano(0), -1);
    }

    private static double min(double[] v) {
        return Arrays.stream(v).filter(x -> !Double.isNaN(x)).min().orElse(Double.NaN);
    }

    private static double max(double[] v) {
        return Arrays.stream(v).filter(x -> !Double.isNaN(x)).max().orElse(Double.NaN);
    }

    private static int argMax(double[] v) {
        int best = -1;
        for (int i = 0; i < v.length; i++) {
            if (!Double.isNaN(v[i]) && (best < 0 || v[i] > v[best])) {
                best = i;
            }
        }
        return best;
    }
}
