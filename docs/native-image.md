# Native executable (GraalVM)

Brisa can be compiled ahead of time into a single native executable with
[GraalVM Native Image](https://www.graalvm.org/native-image/). This is **experimental**: the
JVM build (`mvn javafx:run`, jlink) stays the reference, and every change must still pass
`mvn verify` on the JVM.

JavaFX's native code is linked in statically by HEBI Robotics'
[StaticFX](https://github.com/HebiRobotics/jfx-static-feature) feature
(`us.hebi.graalvm:jfx-static-feature` + `jfx-static-libs`), the same approach as Editora's
`-Pnative` profile. StaticFX ships reachability metadata for all of JavaFX; Brisa only adds
metadata for its own code and libraries.

## Build

Requirements:

- Oracle GraalVM 25 (tested: 25.0.5.1) as `JAVA_HOME`, its `bin` first on `PATH`.
- Linux: a C toolchain and the GTK/X11/GL development packages:
  `sudo apt install build-essential zlib1g-dev libgtk-3-dev libxtst-dev libgl1-mesa-dev`
- macOS: Xcode command line tools. Windows: the MSVC build tools GraalVM documents.

Native Image does not cross-compile: build each platform on that platform.

```sh
mvn -Pnative -DskipTests clean package
./target/brisa
```

Always `clean` when switching between the native and normal builds. The image takes a few
minutes and several GB of memory to build.

## Versions

`jfx-static-libs` must be built from exactly the same OpenJFX commit as the `org.openjfx`
jars, so its version follows `${javafx.version}` (`27.0.1` → `27.0.1-1`; the suffix is
StaticFX's patch level). When upgrading JavaFX, check the
[StaticFX version table](https://github.com/HebiRobotics/jfx-static-feature#versions) for the
matching `jfx-static-libs` and `jfx-static-feature` releases.

## Metadata

`src/native/resources/META-INF/native-image/dev.brisa/brisa/reachability-metadata.json` holds
what Native Image can't see by static analysis:

- **Resources:** Brisa's stylesheets and `LICENSE`, every AtlantaFX theme (any can be picked
  at run time), Ikonli's icon fonts and service files, the dbus-java and slf4j service files.
- **Reflection:** the D-Bus tray objects and structs in `dev.brisa.tray` (dbus-java exports
  and marshals them reflectively), dbus-java's own message and type classes, and JDK classes
  touched by HTTPS and Jackson.

It was produced with GraalVM's tracing agent and then reduced by hand: JavaFX entries are
dropped because StaticFX supplies them, and resource lookups are widened to globs where the
app picks a file at run time (themes). To refresh it after adding a feature:

```sh
GRAALVM_HOME=/path/to/graalvm scripts/native-trace.sh
```

Use the new feature in the window that opens, quit, then merge the relevant new entries from
`target/native-agent/reachability-metadata.json`. Check a suspicious build with
`./target/brisa -XX:MissingRegistrationReportingMode=Warn`, which reports lookups that
are missing from the metadata instead of failing silently.

## Platform notes

- **Linux tray:** the D-Bus StatusNotifierItem tray is covered by the traced metadata.
- **Windows and macOS tray:** these use AWT's `SystemTray`, which hasn't been traced or tested in
  a native image yet. Expect to add AWT metadata there.
- The executable still needs the system's GTK, X11 and GL libraries at run time (Linux),
  like the JVM build. Keep any shared libraries emitted next to it.
