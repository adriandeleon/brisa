# Brisa

A desktop weather app built with JavaFX and AtlantaFX. See [docs/PLAN.md](docs/PLAN.md) for the roadmap.

## Requirements

- JDK 25+
- Maven 3.9+

## Run

```sh
mvn javafx:run
```

## Test

```sh
mvn verify
```

## Tray icon

Preferences → Window → **Show in system tray** shows the selected place's current weather as a
tray icon, with a menu to show the window, refresh or quit. With **Close to tray** on, closing
the window keeps Brisa running there.

- **Linux:** a StatusNotifierItem over D-Bus. KDE supports it natively; GNOME needs the
  [AppIndicator extension](https://extensions.gnome.org/extension/615/appindicator-support/).
- **Windows and macOS:** AWT's system tray. Turning it on takes effect after a restart.

## Native executable (experimental)

With a GraalVM 25 JDK as `JAVA_HOME`:

```sh
mvn -Pnative -DskipTests clean package
./target/brisa
```

See [docs/native-image.md](docs/native-image.md) for requirements and how the metadata is kept up to date.

## License

Brisa is released under the [MIT License](LICENSE).

Weather data by [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
