# Brisa

A desktop weather app built with JavaFX and AtlantaFX. See [docs/PLAN.md](docs/PLAN.md) for the roadmap.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshot-dark.png">
  <img alt="Brisa showing Lisbon at night: the current conditions over an animated starry sky, the hourly forecast with its temperature curve, and the 10-day forecast, with saved places for Tokyo, Vancouver and Cape Town in the sidebar" src="docs/screenshot-light.png">
</picture>

## Install

Download the installer for your system from the
[latest release](https://github.com/adriandeleon/brisa/releases/latest): a DMG for macOS, an MSI
or a ZIP for Windows, and a DEB, RPM or tar.gz for Linux. The release notes explain each. Brisa is
a native executable (GraalVM) everywhere but on Intel Macs, so there is no Java to install.

## Build

Requires JDK 25; the Maven wrapper fetches Maven.

```sh
./mvnw javafx:run                                       # run from source
./mvnw verify                                           # tests
./mvnw clean -Pdist -Dskip.installers=false package     # JVM app image and installers for this OS
```

See [docs/building-and-packaging.md](docs/building-and-packaging.md) and
[docs/release.md](docs/release.md).

## Tray icon

Preferences → Window → **Show in system tray** shows the selected place's current weather as a
tray icon, with a menu to show the window, refresh or quit. With **Close to tray** on, closing
the window keeps Brisa running there.

- **Linux:** a StatusNotifierItem over D-Bus. KDE supports it natively; GNOME needs the
  [AppIndicator extension](https://extensions.gnome.org/extension/615/appindicator-support/).
- **Windows and macOS:** AWT's system tray. Turning it on takes effect after a restart.

## Native executable

The released builds are GraalVM native executables. With a GraalVM 25 JDK as `JAVA_HOME`:

```sh
./mvnw -Pnative -DskipTests clean package                          # target/brisa
./mvnw clean -Pdist,native -Dskip.installers=false package         # as released: image and installers
```

See [docs/native-image.md](docs/native-image.md) for requirements and how the metadata is kept up to date.

## License

Brisa is released under the [MIT License](LICENSE).

Weather data by [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
