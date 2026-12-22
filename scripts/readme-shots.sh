#!/usr/bin/env bash
# Retakes the README's screenshots from the real window: Brisa started from the build on a virtual
# display (Xvfb) at 2x, with a throw-away profile holding four sample places, once in light and once
# in dark. Writes docs/screenshot-light.png and docs/screenshot-dark.png, which the README shows by
# the reader's colour scheme. Run it after any change to how the main window looks.
#
# The places are sample cities, never a real profile's: a README is public. The weather is live
# (Open-Meteo), so every run differs a little.
#
# Needs Linux with xvfb-run, xdotool and ImageMagick's `import`.
#
# Usage: scripts/readme-shots.sh
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
for tool in xvfb-run xdotool import; do
    command -v "$tool" >/dev/null || { echo "readme-shots: needs $tool" >&2; exit 1; }
done

./mvnw -q -B compile
./mvnw -q -B dependency:build-classpath -Dmdep.outputFile=target/shots-classpath.txt -Dmdep.includeScope=runtime
classpath="target/classes:$(cat target/shots-classpath.txt)"

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p docs

for theme in light dark; do
    config="$work/$theme"
    mkdir -p "$config"
    appearance=LIGHT
    [ "$theme" = dark ] && appearance=DARK
    printf '{"appearance": "%s", "units": "METRIC", "hourCycle": "H24"}\n' "$appearance" > "$config/settings.json"
    cat > "$config/locations.json" <<'JSON'
{"version": 1, "selected": 0, "locations": [
 {"id": 2267057, "name": "Lisbon", "region": "Lisbon District", "country": "Portugal", "countryCode": "PT",
  "latitude": 38.72509, "longitude": -9.1498, "timezone": "Europe/Lisbon"},
 {"id": 1850147, "name": "Tokyo", "region": "Tokyo", "country": "Japan", "countryCode": "JP",
  "latitude": 35.6895, "longitude": 139.69171, "timezone": "Asia/Tokyo"},
 {"id": 6173331, "name": "Vancouver", "region": "British Columbia", "country": "Canada", "countryCode": "CA",
  "latitude": 49.24966, "longitude": -123.11934, "timezone": "America/Vancouver"},
 {"id": 3369157, "name": "Cape Town", "region": "Western Cape", "country": "South Africa", "countryCode": "ZA",
  "latitude": -33.92584, "longitude": 18.42322, "timezone": "Africa/Johannesburg"}]}
JSON
    out="$root/docs/screenshot-$theme.png"
    # Started, its window found by class, given time to fetch the weather and settle, the pointer
    # moved off it, then the window alone captured.
    BRISA_CONFIG_DIR="$config" SHOT_CP="$classpath" SHOT_OUT="$out" SHOT_LOG="$config/app.log" \
        xvfb-run -a -s "-screen 0 2560x1800x24" bash -c '
            java -Dglass.gtk.uiScale=2 -cp "$SHOT_CP" dev.brisa.app.Launcher > "$SHOT_LOG" 2>&1 &
            app=$!
            trap "kill $app 2>/dev/null || true" EXIT
            window=$(timeout 60 xdotool search --sync --onlyvisible --class dev.brisa.app.BrisaApp | tail -1)
            sleep 10
            xdotool mousemove 2550 1790
            sleep 1
            import -window "$window" "$SHOT_OUT"
        '
    [ -s "$out" ] || { echo "readme-shots: no $out; the app said:" >&2; cat "$config/app.log" >&2; exit 1; }
    echo "Wrote $out ($(identify -format '%wx%h' "$out"))"
done
