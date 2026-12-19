#!/usr/bin/env bash
# Launches a packaged Brisa and checks that its first window came up.
#
# The app's smoke-test hook (BRISA_SMOKE_TEST=<file>) writes `window-shown` to <file> two seconds
# after the first window is showing, then exits 0. That proves the whole chain a user's launch goes through:
# launcher, bundled runtime, JavaFX natives, and the app's own start-up. A fresh config directory
# keeps the runner's (or your) settings out of it. Linux without a display runs under xvfb-run.
#
# With --tray the settings turn the tray icon on first, so the run also starts the tray (D-Bus on
# Linux, AWT on Windows and macOS) and removes it on the way out: in a native image that is where a
# gap in the reachability metadata shows. On Windows and macOS the icon must come up.
#
# Usage: smoke-test.sh <launcher> <work-dir> [--tray]
set -euo pipefail

launcher="${1:?launcher required}"
work="${2:?work directory required}"
tray="${3:-}"
[ -x "$launcher" ] || [ -f "$launcher" ] || { echo "::error::no launcher at $launcher"; exit 1; }
rm -rf "$work"
mkdir -p "$work/config"
[ "$tray" = --tray ] && echo '{"trayIcon": true}' > "$work/config/settings.json"
marker="$work/smoke.txt"
log="$work/smoke.log"

# An environment variable, not JAVA_TOOL_OPTIONS: a native image reads no JVM options.
export BRISA_SMOKE_TEST="$marker"
export BRISA_CONFIG_DIR="$work/config"

run=("$launcher")
if [ "$(uname -s)" = "Linux" ] && [ -z "${DISPLAY:-}" ] && [ -z "${WAYLAND_DISPLAY:-}" ]; then
    command -v xvfb-run >/dev/null || { echo "::error::no display and no xvfb-run"; exit 1; }
    run=(xvfb-run -a "$launcher")
fi

# A hung start must fail the job rather than hold it until its timeout. Polled rather than `timeout`,
# which macOS lacks.
"${run[@]}" > "$log" 2>&1 &
pid=$!
for _ in $(seq 90); do
    kill -0 "$pid" 2>/dev/null || break
    sleep 1
done
if kill -0 "$pid" 2>/dev/null; then
    echo "::warning::still running after 90 s, stopping it"
    kill "$pid" 2>/dev/null || true
fi
status=0
wait "$pid" || status=$?

echo "--- app output (exit $status) ---"
cat "$log"
echo "---"
if ! grep -q 'window-shown' "$marker" 2>/dev/null; then
    echo "::error::the app did not report its first window within 90 s (exit $status)"
    exit 1
fi
[ "$status" = 0 ] || { echo "::error::the window came up but the app exited with $status"; exit 1; }
# Windows and macOS always have a tray, so there the icon must have come up: the app shrugs off a
# tray that fails (a log line, a note in Preferences), which is how a gap in the native image's AWT
# metadata passed the first 0.10.0 dry run. Linux runners have no D-Bus session to show one on.
if [ "$tray" = --tray ] && [ "$(uname -s)" != Linux ] && ! grep -q 'Tray icon shown' "$log"; then
    echo "::error::the tray icon did not come up (the app's log above says why)"
    exit 1
fi
echo "smoke test: the packaged app opened its window and exited cleanly"
