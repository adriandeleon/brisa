#!/usr/bin/env bash
# Runs Brisa on the JVM under GraalVM's tracing agent, so the reflection and resource
# lookups it makes can be reviewed and merged into
# src/native/resources/META-INF/native-image/dev.brisa/brisa/reachability-metadata.json.
#
# Usage: GRAALVM_HOME=/path/to/graalvm scripts/native-trace.sh
# Then use the app (open Preferences, About, switch themes, enable the tray, ...), quit it,
# and compare target/native-agent/reachability-metadata.json with the committed file.
# Drop JavaFX entries (javafx.*, com.sun.javafx/glass/prism/scenario): StaticFX supplies those.
# The run uses a throwaway config directory, so your settings and places are untouched.
set -euo pipefail
cd "$(dirname "$0")/.."

: "${GRAALVM_HOME:?set GRAALVM_HOME to a GraalVM 25 JDK}"
mvn -q -B compile
mvn -q -B dependency:build-classpath -Dmdep.outputFile=target/runtime-cp.txt -Dmdep.includeScope=runtime

config=$(mktemp -d)
mkdir -p "$config/brisa"
if [[ -f "${XDG_CONFIG_HOME:-$HOME/.config}/brisa/locations.json" ]]; then
    cp "${XDG_CONFIG_HOME:-$HOME/.config}/brisa/locations.json" "$config/brisa/"
fi
echo '{"trayIcon": true}' > "$config/brisa/settings.json"

rm -rf target/native-agent
XDG_CONFIG_HOME="$config" "$GRAALVM_HOME/bin/java" \
    -agentlib:native-image-agent=config-output-dir=target/native-agent \
    -cp "target/classes:$(cat target/runtime-cp.txt)" dev.brisa.app.Launcher
echo "Trace written to target/native-agent/reachability-metadata.json"
