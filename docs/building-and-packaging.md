# Building and packaging

Everything is built with the Maven wrapper. What ships is a GraalVM native executable inside
jpackage's app image, on every target but Intel macOS, which keeps the JVM image (Mirada's
approach). jpackage, Native Image and the JavaFX natives are host-specific, so each OS builds its own
packages; there is no cross-building.

## Local commands

| Command | Produces |
|---|---|
| `./mvnw verify` | Compiles and runs the tests (JDK 25) |
| `./mvnw javafx:run` | Runs the app from the build |
| `./mvnw clean -Pdist,native package` | The native app image: `target/dist/Brisa` (`Brisa.app` on macOS). Needs GraalVM as `JAVA_HOME`, see [native-image.md](native-image.md) |
| `./mvnw clean -Pdist,native -Dskip.installers=false package` | The same, plus this OS's installers in `target/installers` |
| `./mvnw clean -Pdist package` | The JVM app image (jlink runtime and AOT cache), what Intel Macs get |
| `./mvnw -Pnative -DskipTests clean package` | Just the executable, `target/brisa` |
| `./mvnw -Pfatjar package` | `target/brisa-<version>-fat.jar`, runnable with `java -jar` on this OS (not released) |

Run the image's launcher to try it: `target/dist/Brisa/bin/Brisa` (Linux),
`target/dist/Brisa.app/Contents/MacOS/Brisa` (macOS), `target\dist\Brisa\Brisa.exe` (Windows).
`scripts/smoke-test.sh <launcher> <work-dir> [--tray]` does what the release does: it starts the app
with a fresh config directory (with `--tray`, the tray icon turned on) and fails unless the first
window comes up within 90 seconds.

Installer prerequisites: `fakeroot` and `rpm` on Linux (and `dpkg-deb`, which Debian and Ubuntu have),
WiX 3.14 on Windows, Xcode command-line tools on macOS.

## Hooks the packaging uses

- `BRISA_CONFIG_DIR=<absolute path>` puts the settings, places and cache there instead of the
  platform's folders, so a test run never touches a real profile.
- `BRISA_SMOKE_TEST=<file>` (or `-Dbrisa.smokeTest=<file>` on the JVM) writes `window-shown` to the
  file two seconds after the window is up, then quits. An environment variable, because a native
  image reads no `JAVA_TOOL_OPTIONS`.
- `-Dbrisa.aotTrain=1` quits 2.5 s after the window opens (the AOT training run below).

## What `-Pdist` runs

jpackage links the module path (every dependency is a real JPMS module; StaticFX's jars are left out)
into an app image with `dev.brisa/dev.brisa.app.Launcher` as its main class. With `native` too, the
native profile has already compiled `target/brisa` at `prepare-package`. Then the pom runs these
scripts, in order:

| Script | What it does |
|---|---|
| `scripts/add-notices.sh` | Copies `LICENSE` and `NOTICE` into the image's app directory |
| `scripts/native-app-image.sh` | `native` only: puts the executable in place of jpackage's launcher, the JDK libraries the build left beside it (AWT) next to it, and removes the Java runtime. On Windows it adds the Visual C++ runtime and runs `scripts/CheckWindowsDlls.java` |
| `scripts/aot-train.sh` | JVM image only: records the AOT cache into the image (see below) |
| `scripts/fix-mac-bundle-version.sh` | macOS: writes the real version into `Info.plist` (jpackage refuses a 0.x version there) and re-seals the bundle ad hoc |
| `scripts/sign-mac-app.sh` | macOS: Developer ID signing with `packaging/macos/Brisa.entitlements`. A no-op unless `BRISA_MAC_SIGN_IDENTITY` is set |
| `scripts/build-installers.sh` | Only with `-Dskip.installers=false`: wraps the finished image into installers |

jpackage's image stays the container even for the native build because the installers are made from
it (`--app-image`): its `.jpackage.xml`, the launcher's name and the menu entries are what the deb,
rpm and msi carry. Only what is inside changes.

**AOT cache (JDK 25, JVM image only).** `scripts/aot-train.sh` runs the finished image once, in a
fresh config folder, with `-XX:AOTCacheOutput`: the app opens its window, waits 2.5 s and exits, and
the classes it loaded are archived as `brisa.aot` in the image's app folder. The launcher starts with
`-XX:AOTCache=$APPDIR/brisa.aot`. The training run needs a display (Linux CI uses `xvfb-run`).
Without one, or when training fails, the build still succeeds with a warning and the app starts
uncached; the Intel macOS release sets `BRISA_REQUIRE_AOT=1` so it cannot ship without its cache.

## Downloads

| OS | Files | Notes |
|---|---|---|
| macOS | `.dmg` | Made with `hdiutil` (jpackage's dmg step wants a Java runtime in the bundle). Signed with the Developer ID identity when one is set, then notarized by the release |
| Windows | `.msi`, `.zip` | The msi: per-user install, Start menu entry, desktop shortcut. The `--win-upgrade-uuid` in `build-installers.sh` must **never change** after the first release, or upgrades install side by side. The zip is the app image, to run without installing |
| Linux | `.deb`, `.rpm`, `.tar.gz` | Same image in each. The deb also owns the AppStream metainfo, the theme icon and a Debian `copyright` file; the rpm installs only under `/opt` |

The Linux packages install to `/opt/brisa`. The menu entry comes from `packaging/linux/Brisa.desktop`;
its name must match the launcher (`Brisa`) exactly, or jpackage silently ships its own without
`StartupWMClass`. `StartupWMClass` is `dev.brisa.app.BrisaApp`, the JavaFX application class, which is
how a desktop matches a running window to its launcher; the native executable sets the same class.

`packaging/linux/io.github.adriandeleon.Brisa.metainfo.xml` is what GNOME Software and KDE Discover
show. Add a `<release>` to it for every version.

## Things that will bite you (most learned by Mirada first)

- **The deb's dependencies are a hand-kept list.** jpackage adds a package for every library the
  image reaches, as the build host's dpkg names it: for a native image that is the whole GTK closure
  under Ubuntu 24.04's names (`libgtk-3-0t64`), which Debian 12 and Ubuntu 22.04 cannot install.
  `build-installers.sh` replaces the field with its own list (t64 names with the old ones as
  alternatives). Recheck it with `readelf -d` after a JavaFX or GraalVM upgrade; the release
  installs the deb with apt and starts it.
- **The deb installs no menu entry at configure time.** jpackage's own `postinst` runs
  `xdg-desktop-menu install`, which fails the whole install on a system with no menu directory or
  no xdg-utils (the first 0.10.0 dry run, on GitHub's runners). `packaging/linux/postinst` and
  `prerm` are jpackage's templates without those commands, and `build-installers.sh` adds the menu
  entry as a file the deb owns, `/usr/share/applications/brisa-Brisa.desktop`. jpackage substitutes
  its placeholders even inside those scripts' comments: name none of them there.
- **The Linux runners are pinned, never `ubuntu-latest`.** A native image needs the glibc symbol
  versions of the machine that built it. The release fails when anything in the image needs more
  than Ubuntu 22.04's glibc 2.35; move the runner only when that check passes.
- **The Windows image carries the Visual C++ runtime.** The executable and AWT's DLLs import
  `vcruntime140.dll`, `vcruntime140_1.dll` and `msvcp140.dll`, which Windows does not include and
  GitHub's runners do. `native-app-image.sh` copies them from Visual Studio's redistributable
  folder, and `CheckWindowsDlls.java` fails on any DLL that is neither in the image nor part of
  Windows.
- **jpackage puts the whole launcher in the MSI as its Add/Remove Programs icon.** For the native
  image that doubled Mirada's MSI. `build-installers.sh` writes an `overrides.wxi` pointing jpackage's
  `JpIcon` at the `.ico`; the release fails an MSI larger than the app it installs.
- **The tray in a native image needs per-platform metadata.** Windows' and macOS's tray is AWT's,
  whose JNI differs per platform. The release runs a second smoke test with the tray on, and the
  Native metadata workflow records what is missing ([native-image.md](native-image.md)).
- **`hdiutil` fails now and then on GitHub's Mac runners** ("Resource busy"); the script retries.

## README screenshots

`scripts/readme-shots.sh` retakes `docs/screenshot-light.png` and `docs/screenshot-dark.png`: it
starts the app from the build on a virtual display (Xvfb) at 2x, with a throw-away profile holding
four sample cities, and captures the window in light and in dark. The weather is live, so each run
differs a little. Needs `xvfb-run`, `xdotool` and ImageMagick; run it after any change to how the
main window looks.

## Icons

`branding/brisa.svg` is the single source. After changing it, run `scripts/make-icons.sh`
(ImageMagick 7 and a JDK; rsvg-convert when installed) and commit what it writes:

- `packaging/icons/brisa.png` (512 px, Linux), `.ico` (16 to 256 px, Windows), `.icns` (128 to
  1024 px, macOS, written by `scripts/Icns.java`)
- `src/main/resources/dev/brisa/icons/app-{16,32,64,128,256}.png`, the window icons

Without rsvg-convert, ImageMagick's built-in SVG renderer draws the icon. It ignores strokes and
gradients, so the SVG uses filled shapes only.

## Release builds

`.github/workflows/release.yml` runs `-Pdist,native -Dskip.installers=false verify` (`-Pdist` on
Intel macOS) on five runners, smoke-tests each image twice (the second time with the tray on),
installs the deb and the msi and starts them, and renames every file to
`Brisa-<version>-<target>.<ext>`:

| Target | Runner | Build | Downloads |
|---|---|---|---|
| `linux-x64` | `ubuntu-24.04` | native | `.deb`, `.rpm`, `.tar.gz`, each with a `.asc` |
| `linux-arm64` | `ubuntu-24.04-arm` | native | `.deb`, `.rpm`, `.tar.gz`, each with a `.asc` |
| `macos-arm64` | `macos-15` | native | `.dmg` (signed, notarized, stapled) |
| `macos-x64` | `macos-15-intel` | JVM | `.dmg` (signed, notarized, stapled) |
| `windows-x64` | `windows-latest` | native | `.msi`, `.zip` |

The native legs use Oracle GraalVM 25.4: 25.0 has no AWT on macOS, and the tray there is AWT's.
GraalVM 25.4 no longer targets Intel macOS, hence the JVM image there.

Windows on ARM has no build: OpenJFX publishes no `win-aarch64` natives yet, so those users run the
x64 MSI under emulation. See [release.md](release.md) for signing and publishing.
