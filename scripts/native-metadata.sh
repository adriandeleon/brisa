#!/usr/bin/env bash
# Records Brisa's reachability metadata for the native image without anyone at the keyboard: one
# start on the JVM under GraalVM's tracing agent, with the tray on and the saved places of a fresh
# config folder, through the smoke-test hook (window shown, two seconds, quit). The agent merges what
# it sees into the committed file, so this adds and never drops.
#
# Each platform's AWT reaches its own JNI, and the Windows and macOS tray is AWT's, so the committed
# file is the union of runs on Linux, macOS and Windows: the Native metadata workflow runs this on
# the two this machine is not (docs/native-image.md has the steps). For the paths a start does not
# take (Preferences, About, search), scripts/native-trace.sh runs the app for you to use.
#
# JavaFX's own entries (its types, resources and native libraries) are dropped afterwards: StaticFX
# supplies them, as native-trace.sh's note says.
#
# Usage: GRAALVM_HOME=/path/to/graalvm scripts/native-metadata.sh
set -euo pipefail

graal="${GRAALVM_HOME:?set GRAALVM_HOME to a GraalVM 25 JDK}"
# Windows' JAVA_HOME is C:\..., which Git Bash runs only in its own form.
command -v cygpath >/dev/null 2>&1 && graal="$(cygpath -u "$graal")"
cd "$(dirname "$0")/.."
out=src/native/resources/META-INF/native-image/dev.brisa/brisa

mvn=./mvnw
[ -n "${MVN:-}" ] && mvn="$MVN"
$mvn -q -B compile
$mvn -q -B dependency:build-classpath -Dmdep.outputFile=target/native-classpath.txt -Dmdep.includeScope=runtime
separator=":"
case "$(uname -s)" in MINGW* | MSYS* | CYGWIN*) separator=";" ;; esac
classpath="target/classes$separator$(cat target/native-classpath.txt)"

config="$(mktemp -d)"
trap 'rm -rf "$config"' EXIT
echo '{"trayIcon": true}' > "$config/settings.json"
cat > "$config/locations.json" <<'JSON'
{"version": 1, "selected": 0, "locations": [{"id": 3143244, "name": "Oslo", "region": "Oslo",
 "country": "Norway", "countryCode": "NO", "latitude": 59.91, "longitude": 10.75,
 "timezone": "Europe/Oslo"}]}
JSON

trace() {
    rm -f "$config/marker"
    BRISA_CONFIG_DIR="$config" BRISA_SMOKE_TEST="$config/marker" \
        "$graal/bin/java" -agentlib:native-image-agent=config-merge-dir="$out" "$@" \
        -cp "$classpath" dev.brisa.app.Launcher
    grep -q window-shown "$config/marker" || { echo "the traced run did not show its window" >&2; exit 1; }
}
trace
# macOS: AWT draws through Metal on the JVM, but the native image has no java.home to load Metal's
# shaders from, so its AWT falls back to OpenGL, whose JNI lookups (sun.java2d.opengl.OGLSurfaceData
# first) the Metal run never makes. Missing, they stopped the native app's main loop with the tray
# on (the third 0.10.0 dry run). A second run on OpenGL records them.
if [ "$(uname -s)" = Darwin ]; then
    trace -Dsun.java2d.metal=false
fi

python="$(command -v python3 || command -v python)"
"$python" - "$out/reachability-metadata.json" <<'PY'
import fnmatch, json, sys
path = sys.argv[1]
data = json.load(open(path))
native = (".so", ".dylib", ".dll")
javafx_types = ("javafx.", "com.sun.javafx.", "com.sun.glass.", "com.sun.prism.", "com.sun.scenario.")
javafx_paths = ("javafx/", "com/sun/javafx/", "com/sun/glass/", "com/sun/prism/", "com/sun/scenario/")
# The hand-written wildcards (dev/brisa/**/*.css, ...) already cover what the agent lists file by
# file, and the controls bundle that JavaFX's skins ask for stays (it is listed by hand).
wildcards = [r["glob"] for r in data.get("resources", []) if "*" in str(r.get("glob", ""))]
def keep_resource(r):
    if "bundle" in r:
        return True
    name = str(r.get("glob", ""))
    if name.endswith(native) or name.startswith(javafx_paths):
        return False
    return "*" in name or not any(fnmatch.fnmatch(name, w.replace("**/", "*")) for w in wildcards)
for key in ("reflection", "jni"):
    if key in data:
        data[key] = [e for e in data[key] if not str(e.get("type", "")).startswith(javafx_types)]
data["resources"] = [r for r in data.get("resources", []) if keep_resource(r)]
json.dump(data, open(path, "w"), indent=2)
open(path, "a").write("\n")
PY
echo "metadata in $out:"
ls -la "$out"
