#!/usr/bin/env bash
# Renders the README's screenshots (docs/images/brisa-{light,dark}.png) from a fresh build, on
# JavaFX's headless platform: no window opens, and your own settings and places are untouched
# (the app runs with throwaway XDG directories holding a few saved places).
#
# Needs network access: the forecast is live Open-Meteo data.
#
#   scripts/screenshots.sh
set -euo pipefail

cd "$(dirname "$0")/.."
out=docs/images
mkdir -p "$out"

./mvnw -q -DskipTests package
classpath=$(./mvnw -q dependency:build-classpath -Dmdep.outputFile=/dev/stdout -Dmdep.includeScope=runtime)

shoot() { # appearance file
    local profile
    profile=$(mktemp -d)
    mkdir -p "$profile/config/brisa" "$profile/cache"
    cat > "$profile/config/brisa/settings.json" <<EOF
{ "appearance": "$1", "units": "METRIC", "hourCycle": "H24" }
EOF
    cat > "$profile/config/brisa/window.json" <<EOF
{ "x": 0, "y": 0, "width": 1120, "height": 900, "maximized": false }
EOF
    cat > "$profile/config/brisa/locations.json" <<'EOF'
{
  "version": 1,
  "selected": 0,
  "locations": [
    { "id": 3117735, "name": "Madrid", "region": "Madrid", "country": "Spain", "countryCode": "ES",
      "latitude": 40.4165, "longitude": -3.70256, "timezone": "Europe/Madrid" },
    { "id": 3143244, "name": "Oslo", "region": "Oslo", "country": "Norway", "countryCode": "NO",
      "latitude": 59.91273, "longitude": 10.74609, "timezone": "Europe/Oslo" },
    { "id": 1850147, "name": "Tokyo", "region": "Tokyo", "country": "Japan", "countryCode": "JP",
      "latitude": 35.6895, "longitude": 139.69171, "timezone": "Asia/Tokyo" },
    { "id": 5128581, "name": "New York", "region": "New York", "country": "United States",
      "countryCode": "US", "latitude": 40.71427, "longitude": -74.00597, "timezone": "America/New_York" }
  ]
}
EOF
    XDG_CONFIG_HOME="$profile/config" XDG_CACHE_HOME="$profile/cache" \
        java --enable-native-access=javafx.graphics \
            -Dglass.platform=Headless -Dprism.order=sw -Djava.awt.headless=true \
            -Dbrisa.screenshot="$2" \
            --module-path "target/classes:$classpath" -m dev.brisa/dev.brisa.app.Launcher
    rm -rf "$profile"
    test -s "$2" || { echo "No screenshot written to $2" >&2; exit 1; }
    echo "Wrote $2"
}

shoot LIGHT "$out/brisa-light.png"
shoot DARK "$out/brisa-dark.png"
