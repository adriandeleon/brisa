# Changelog

All notable changes to Brisa are documented in this file.

The format is based on [Keep a Changelog 1.1](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each entry opens with a bold
one-line summary written for users.

## [Unreleased]

## [0.11.1] - 2026-12-22

### Added

- **Hide the forecast's extra sections:** Preferences → Forecast has switches for the day details
  (the charts for the day you pick) and the detail tiles. With the tiles off, the 10-day forecast
  takes the full width.
- **Celsius and Fahrenheit at once:** Preferences → Units & time has a Temperature choice of
  Celsius, Fahrenheit or Both. With Both, pick the primary scale; the other is shown smaller beside
  it, and in parentheses in tooltips and the tray. Temperature is now set apart from the other
  units (wind, rain, pressure and distance); your current scale carries over.
- **About shows who made Brisa,** with links to the author's homepage and the source code on GitHub.

## [0.11.0] - 2026-12-20

### Added

- **Brisa remembers its window:** it reopens at the size and place you left it, maximized if it
  was, and back on screen if that monitor is gone. The position is saved as you move the window,
  so it survives logging out with Brisa still open.
- **About Brisa shows the version** you're running.
- **Follows the system's reduced-motion setting,** as well as the Reduce motion switch in
  Preferences, which shows when the system has turned it on.

### Changed

- **Easier on the battery:** the animated sky draws at most 30 frames a second, and stops while
  the window is minimized or the sky is scrolled out of view.
- **Clearer error messages** when the weather can't be loaded, instead of technical details.

### Fixed

- **Starting Brisa loaded the forecast twice.**
- **"Updated … ago" stays current** between refreshes.
- **Section and tile headings are capitalized correctly in Turkish** and other languages with
  their own casing rules.
- **Clicking through days quickly no longer makes the page jump** while it scrolls to the day's
  detail.

## [0.10.0] - 2026-12-19

### Added

- **The weather where you are, and anywhere else:** search for a city and keep a list of saved
  places, each card showing its current temperature, conditions and the day's high and low.
- **Current conditions at a glance,** over an animated sky that follows the weather and the time of
  day (still with Reduce motion on).
- **Hourly and 10-day forecasts:** a scrollable 24-hour strip with a temperature curve, and ten days
  with temperature range bars.
- **Day detail:** pick a day for hourly charts of its temperature, rain, wind and more.
- **Detail tiles:** feels like, UV index, wind, sunrise and sunset, precipitation, humidity,
  visibility, pressure and air quality.
- **Preferences:** metric or imperial units, 12- or 24-hour time, light, dark or system style,
  three color themes, and reduced motion.
- **An integrated title bar** with a File, View and Help menu bar; switch back to the system title
  bar in Preferences.
- **A system tray icon** with the current weather, and closing to the tray (Preferences → Window).
- **Keyboard shortcuts** for search, refresh, switching places and the sidebar (`Ctrl+/` lists them).
- **Downloads for Linux (deb, rpm, tar.gz), macOS (dmg) and Windows (msi, zip).**
- **A native executable:** built with GraalVM, so Brisa starts fast and needs no Java (Intel Macs
  get a bundled Java runtime instead).
