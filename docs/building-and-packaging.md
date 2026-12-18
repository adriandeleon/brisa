# Building and packaging

Everything is built with the Maven wrapper on JDK 25. jpackage and the JavaFX natives are
host-specific, so each OS builds its own packages; there is no cross-building. The pipeline is
adapted from the `javafx-app-template` family's.

## Local commands

| Command | Produces |
|---|---|
| `./mvnw verify` | Compiles and runs the tests |
| `./mvnw javafx:run` | Runs the app from the build |
| `./mvnw clean -Pdist package` | The app image: `target/dist/Brisa` (`Brisa.app` on macOS) |
| `./mvnw clean -Pdist -Dskip.installers=false package` | The image, plus this OS's installers in `target/installers` |
| `./mvnw -Pfatjar package` | `target/brisa-<version>-fat.jar`, runnable with `java -jar` on this OS |
| `./mvnw -Pnative -DskipTests clean package` | An experimental GraalVM executable, see [native-image.md](native-image.md) |

Run the image's launcher to try it: `target/dist/Brisa/bin/Brisa` (Linux),
`target/dist/Brisa.app/Contents/MacOS/Brisa` (macOS), `target\dist\Brisa\Brisa.exe` (Windows).
`scripts/smoke-test.sh <launcher> <work-dir>` does what the release does: it starts the app with a
fresh config directory and fails unless the first window comes up within 90 seconds.

Installer prerequisites: `fakeroot` and `rpm` on Linux (and `dpkg-deb`, which Debian and Ubuntu have),
WiX 3.14 on Windows, Xcode command-line tools on macOS.

## Hooks the packaging uses

- `BRISA_CONFIG_DIR=<absolute path>` puts the settings, places and cache there instead of the
  platform's folders, so a test run never touches a real profile.
- `-Dbrisa.smokeTest=<file>` writes `window-shown` to the file once the window is up, then quits.
- `-Dbrisa.aotTrain=1` quits 2.5 s after the window opens (the AOT training run below).

## What `-Pdist` runs

jpackage links the module path (every dependency is a real JPMS module) into an app image with
`dev.brisa/dev.brisa.app.Launcher` as its main class. Then the pom runs these scripts, in order:

| Script | What it does |
|---|---|
| `scripts/add-notices.sh` | Copies `LICENSE` and `NOTICE` into the image's app directory |
| `scripts/aot-train.sh` | Records the AOT cache into the image (see below) |
| `scripts/fix-mac-bundle-version.sh` | macOS: writes the real version into `Info.plist` (jpackage refuses a 0.x version there) and re-seals the bundle ad hoc |
| `scripts/sign-mac-app.sh` | macOS: Developer ID signing with `packaging/macos/Brisa.entitlements`. A no-op unless `BRISA_MAC_SIGN_IDENTITY` is set |
| `scripts/build-installers.sh` | Only with `-Dskip.installers=false`: wraps the finished image into installers |

**AOT cache (JDK 25).** `scripts/aot-train.sh` runs the finished image once, in a fresh config folder,
with `-XX:AOTCacheOutput`: the app opens its window, waits 2.5 s and exits, and the classes it loaded
are archived as `brisa.aot` in the image's app folder. The launcher starts with
`-XX:AOTCache=$APPDIR/brisa.aot`. The training run needs a display (Linux CI uses `xvfb-run`).
Without one, or when training fails, the build still succeeds with a warning and the app starts
uncached; the release sets `BRISA_REQUIRE_AOT=1` so a release cannot ship without its cache. The step
runs after the notices and before the macOS version fix and signing, so the signature covers the cache.

## Installers

| OS | Files | Notes |
|---|---|---|
| macOS | `.dmg` | Signed with the Developer ID identity when one is set, then notarized by the release |
| Windows | `.msi` | Per-user install, Start menu entry, desktop shortcut. The `--win-upgrade-uuid` in `build-installers.sh` must **never change** after the first release, or upgrades install side by side |
| Linux | `.deb`, `.rpm`, `.tar.gz`, `.AppImage` | Same image in each. The deb also owns the AppStream metainfo, the theme icon and a Debian `copyright` file; the rpm installs only under `/opt` |

The Linux packages install to `/opt/brisa`. The menu entry comes from `packaging/linux/Brisa.desktop`;
its name must match the launcher (`Brisa`) exactly, or jpackage silently ships its own without
`StartupWMClass`. `StartupWMClass` is `dev.brisa.app.BrisaApp`, the JavaFX application class, which is
how a desktop matches a running window to its launcher.

The deb and rpm declare JavaFX's system libraries (GTK 3, GL, X11, Pango, fontconfig, FreeType)
themselves, because the bundler cannot see natives that JavaFX unpacks at run time. Recheck the list
in `build-installers.sh` after a JavaFX upgrade.

`packaging/linux/io.github.adriandeleon.Brisa.metainfo.xml` is what GNOME Software and KDE Discover
show. Add a `<release>` to it for every version.

## Icons

`branding/brisa.svg` is the single source. After changing it, run `scripts/make-icons.sh`
(ImageMagick 7 and a JDK; rsvg-convert when installed) and commit what it writes:

- `packaging/icons/brisa.png` (512 px, Linux), `.ico` (16 to 256 px, Windows), `.icns` (128 to
  1024 px, macOS, written by `scripts/Icns.java`)
- `src/main/resources/dev/brisa/icons/app-{16,32,64,128,256}.png`, the window icons

Without rsvg-convert, ImageMagick's built-in SVG renderer draws the icon. It ignores strokes and
gradients, so the SVG uses filled shapes only.

## Release builds

`.github/workflows/release.yml` runs `-Pdist -Dskip.installers=false verify` on five runners and
renames every file to `Brisa-<version>-<target>.<ext>`:

| Target | Runner | Downloads |
|---|---|---|
| `linux-x64` | `ubuntu-latest` | `.deb`, `.rpm`, `.AppImage`, `.tar.gz`, `.jar`, each with a `.asc` |
| `linux-arm64` | `ubuntu-24.04-arm` | `.deb`, `.rpm`, `.AppImage`, `.tar.gz`, `.jar`, each with a `.asc` |
| `macos-arm64` | `macos-15` | `.dmg` (signed, notarized, stapled) |
| `macos-x64` | `macos-15-intel` | `.dmg` (signed, notarized, stapled) |
| `windows-x64` | `windows-latest` | `.msi`, `.jar` |

Windows on ARM has no build: OpenJFX publishes no `win-aarch64` natives yet, so those users run the
x64 MSI under emulation. See [release.md](release.md) for signing and publishing.
