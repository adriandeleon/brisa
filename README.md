# Brisa

A desktop weather app built with JavaFX and AtlantaFX. See [docs/PLAN.md](docs/PLAN.md) for the roadmap.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/brisa-dark.png">
  <img alt="Brisa showing Madrid: the current weather over an animated sky, the hourly and 10-day forecasts, and detail tiles, with saved places in the sidebar" src="docs/images/brisa-light.png">
</picture>

<sub>Regenerate with `scripts/screenshots.sh`.</sub>

## Install

Download the installer for your system from the
[latest release](https://github.com/adriandeleon/brisa/releases/latest): a DMG for macOS, an MSI
or a ZIP for Windows, and a DEB, RPM or tar.gz for Linux. The release notes explain each. Brisa is
a native executable (GraalVM) everywhere but on Intel Macs, so there is no Java to install.

On Debian, Ubuntu and their derivatives, Brisa is also in the [Vitrina](https://vitrina-project.dev)
apt repository (amd64 and arm64), so `sudo apt upgrade` keeps it up to date:

```bash
sudo install -d -m 0755 /etc/apt/keyrings
curl -fsSL https://vitrina-project.dev/vitrina.asc | sudo tee /etc/apt/keyrings/vitrina.asc > /dev/null
sudo tee /etc/apt/sources.list.d/vitrina.sources > /dev/null <<'EOF'
Types: deb
URIs: https://vitrina-project.dev/apt
Suites: stable
Components: main
Architectures: amd64 arm64
Signed-By: /etc/apt/keyrings/vitrina.asc
EOF
sudo apt update
sudo apt install brisa
```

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
