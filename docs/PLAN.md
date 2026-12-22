# Brisa — Plan

A desktop weather app built with JavaFX + AtlantaFX, drawing UI/UX inspiration from
macOS Weather, GNOME Weather and Windows Weather.

## 1. Inspiration synthesis

| App | Borrow | Skip |
|---|---|---|
| **macOS Weather** | Big "hero" (location, temp, condition, H/L) over a full-bleed background that reflects condition + time of day; 10-day list with gradient temperature-range bars; modular tiles (UV, wind compass, sunrise/sunset, feels-like, humidity, pressure, visibility, AQI); sidebar where each saved city is a mini-card | Heavy 3D animation |
| **GNOME Weather** | Restraint: header bar, search popover to add places, hourly temperature line chart with icons, follows system dark/light, adaptive layout | Sparse data density |
| **Windows Weather** | Selected-day detail with tabbed metric charts (temp, precip, wind, humidity, UV, AQI); left navigation rail | Ad/news density, MSN feed |

**Direction:** GNOME's calm structure + macOS's visual hero and tiles + Windows' per-day detail charts.

## 2. Layout

```
┌──────────┬──────────────────────────────────────────────┐
│ [search] │  Hero: City · 21° · Partly cloudy · H24 L14  │
│ ──────── │  (dynamic gradient/particle background)      │
│ ▣ Madrid │──────────────────────────────────────────────│
│ ▢ Oslo   │  Hourly: temperature curve + icons + precip   │
│ ▢ Tokyo  │──────────────────────────────────────────────│
│          │  10-day list    │  Tiles (2–3 col grid)       │
│          │  ▬▬▬━━━▬ bars   │  UV · Wind · Sun · AQI ...  │
│ ⚙ Prefs  │──────────────────────────────────────────────│
│          │  Day detail (tabs: Temp/Precip/Wind/UV/AQI)  │
└──────────┴──────────────────────────────────────────────┘
```

Narrow windows: sidebar collapses into an AtlantaFX drawer; tiles reflow to one column.

## 3. Stack

- **Java 25 + JavaFX 27**, JPMS (`module-info`), **Maven** with `javafx-maven-plugin`
- **AtlantaFX 3.0.0** — default Cupertino Light/Dark; Primer and Nord selectable;
  follows OS scheme via `Platform.getPreferences().colorSchemeProperty()`
- **Open-Meteo** (no API key): forecast, geocoding, air-quality endpoints
- `java.net.http.HttpClient` + **Jackson**; records for the domain model
- **Ikonli** — Feather for chrome, Weather Icons pack for conditions
- Custom charts from scene-graph shapes (Path), not Canvas or stock JavaFX charts, so AtlantaFX theme colors apply via CSS
- Code-only views (no FXML), MVVM-ish: ViewModel per view with JavaFX properties
- Tests: **JUnit** with recorded JSON fixtures for the data layer; UI smoke tests on JavaFX's built-in headless platform (no TestFX or Monocle, which has no JavaFX 27 build)

## 4. Package structure

```
dev.brisa
├── app        BrisaApp, ThemeController, Settings/AppSettings/SettingsStore
├── data       OpenMeteoClient, GeocodingClient, AirQualityClient, DTOs
├── domain     Forecast, Hourly, Daily, Location, WeatherCode (WMO→icon/label/bg), Units
├── service    WeatherService (cache + refresh scheduling), LocationStore, Settings
├── ui         WeatherIcon (WMO → Weather Icons), TimeFormats
│   ├── shell      App shell, header bar, responsive layout
│   ├── locations  LocationSidebar (search + saved place cards), LocationsViewModel
│   ├── forecast   ForecastView + ViewModel, HeroPane, HourlyStrip, DailyList/TempRangeBar, TileGrid
│   ├── settings   PreferencesPane, ShortcutsPane, Shortcuts registry
│   └── detail     DayDetailPane (tabbed metric charts)
└── util       Async (virtual threads → Platform.runLater), formatting
```

## 5. Milestones

1. ✅ **Scaffold** — Maven project, AtlantaFX theme, empty shell following system dark/light, `mvn javafx:run` works
2. ✅ **Data layer** — Open-Meteo client, WMO code mapping, units (metric/imperial), on-disk cache
   (`~/.cache/brisa`), tests
3. ✅ **Core screen** — hero, hourly chart, 10-day list with range bars, tile grid (single hard-coded city)
4. ✅ **Locations** — debounced search, favorites, drag-reorder sidebar, persisted in `~/.config/brisa`
5. ✅ **Polish** — animated backgrounds (reduced-motion toggle), transitions, settings
   (units, theme, 12/24h), keyboard navigation, accessibility labels
6. ✅ **Day detail** — Windows-style tabbed charts for the selected day
7. ✅ **Packaging** — a GraalVM native executable (JVM image on Intel macOS) in `jpackage`'s app image: `.deb`/`.rpm`/tar.gz, `.dmg`, `.msi`/zip via a GitHub Actions matrix; JReleaser publishes

**Later (not v1):** radar map (RainViewer tiles), severe-weather alerts, mini widget, historical comparison. (The tray icon shipped early.)

## 6. Decisions

- Provider: **Open-Meteo**
- Location: **search only** in v1 (no IP geolocation)
- Base package / groupId: **`dev.brisa`**
