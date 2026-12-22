# Native executable (GraalVM)

Brisa ships as a native executable compiled ahead of time by
[GraalVM Native Image](https://www.graalvm.org/native-image/), on Linux (x64, arm64), Windows and
Apple Silicon. Intel Macs get the JVM image, as GraalVM 25.4 no longer targets them. The JVM build
(`./mvnw javafx:run`, `./mvnw verify`) stays what development and the tests run on, so every change
must still pass `./mvnw verify` on the JVM.

JavaFX's native code is linked in statically by HEBI Robotics'
[StaticFX](https://github.com/HebiRobotics/jfx-static-feature) feature
(`us.hebi.graalvm:jfx-static-feature` + `jfx-static-libs`), the same approach as Editora's and
Mirada's `-Pnative` profiles. StaticFX ships reachability metadata for all of JavaFX; Brisa only adds
metadata for its own code and libraries.

How the executable gets into the app image and the installers is in
[building-and-packaging.md](building-and-packaging.md).

## Build

Requirements:

- Oracle GraalVM 25 as `JAVA_HOME`, its `bin` first on `PATH`. The release uses 25.4, which macOS
  needs (25.0 has no AWT there, and the tray is AWT's); 25.0.5.1 builds a working Linux image.
- Linux: a C toolchain and the GTK/X11/GL development packages:
  `sudo apt install build-essential zlib1g-dev libgtk-3-dev libxtst-dev libxxf86vm-dev libgl1-mesa-dev`
- macOS: Xcode command line tools. Windows: the MSVC build tools GraalVM documents.

Native Image does not cross-compile: build each platform on that platform.

```sh
./mvnw -Pnative -DskipTests clean package          # just target/brisa
./mvnw -Pdist,native -DskipTests clean package     # the app image, as released
```

Always `clean` when switching between the native and JVM builds. The image takes a few minutes and
several GB of memory to build, and is about 100 MB.

## Versions

`jfx-static-libs` must be built from exactly the same OpenJFX commit as the `org.openjfx`
jars, so its version follows `${javafx.version}` (`27.0.1` → `27.0.1-1`; the suffix is
StaticFX's patch level). When upgrading JavaFX, check the
[StaticFX version table](https://github.com/HebiRobotics/jfx-static-feature#versions) for the
matching `jfx-static-libs` and `jfx-static-feature` releases.

## Metadata

`src/native/resources/META-INF/native-image/dev.brisa/brisa/reachability-metadata.json` holds
what Native Image can't see by static analysis:

- **Resources:** Brisa's stylesheets, window icons, `LICENSE` and `version.properties` (the
  version in the User-Agent, filled in by Maven), its message bundle
  (`dev.brisa.i18n.messages`, listed as a bundle and as a `*.properties` glob so that translations
  added later are included), every AtlantaFX theme (any can be picked at run time), Ikonli's icon
  fonts and service files, the dbus-java and slf4j service files.
- **Reflection:** the D-Bus tray objects and structs in `dev.brisa.tray` (dbus-java exports
  and marshals them reflectively), dbus-java's own message and type classes, and JDK classes
  touched by HTTPS and Jackson.

It was produced with GraalVM's tracing agent and then reduced by hand: JavaFX entries are dropped
because StaticFX supplies them, and resource lookups are widened to globs where the app picks a file
at run time (themes). A gap shows only when the missing thing is used, as a crash or a blank: the
window icons, added after the first recording, stopped the native app from starting at all until
they were listed.

Two scripts record it:

- `GRAALVM_HOME=… scripts/native-metadata.sh` starts the app once under the agent with the tray on,
  through the smoke-test hook, and merges what it saw into the committed file, dropping JavaFX's
  entries. No one needs to be at the keyboard, so it also runs in CI.
- `GRAALVM_HOME=… scripts/native-trace.sh` opens the app for you to use (Preferences, About, search,
  themes) and writes `target/native-agent/reachability-metadata.json`; merge the relevant new
  entries by hand.

**Windows and macOS.** Their tray is AWT's, whose JNI differs per platform, and a Linux recording
never reaches it. The **Native metadata** workflow (`.github/workflows/native-metadata.yml`, run by
hand) runs `native-metadata.sh` on both and uploads the merged files. Join them and commit:

```sh
gh run download <run> -D target/metadata
native-image-configure generate \
    --input-dir=target/metadata/metadata-macos --input-dir=target/metadata/metadata-windows \
    --output-dir=src/native/resources/META-INF/native-image/dev.brisa/brisa
```

Run it after anything that reflects, loads resources or calls natively, and whenever the release's
`--tray` smoke test fails on Windows or macOS. Check a suspicious build with
`./target/brisa -XX:MissingRegistrationReportingMode=Warn`, which reports lookups that are missing
from the metadata instead of failing.

## Platform notes

- **Linux tray:** the D-Bus StatusNotifierItem tray is covered by the recorded metadata and has been
  tested natively.
- **Windows and macOS tray:** AWT's `SystemTray`. The first 0.10.0 dry run built both images
  without AWT's metadata, and the tray failed to start there (`java.awt.Toolkit`,
  `java.awt.event.InputEvent`) while the app carried on. The Native metadata workflow recorded it on
  both, and the release's `--tray` smoke test now fails on those two when the icon does not appear.
- The executable still needs the system's GTK, X11 and GL libraries at run time (Linux), like the
  JVM build, and the JDK libraries the build leaves beside it (`*.so`, `*.dylib`, `*.dll`) must stay
  next to it.
