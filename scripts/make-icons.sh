#!/usr/bin/env bash
# Generates every icon the build and the app use from the one source, branding/brisa.svg:
#
#   packaging/icons/brisa.png   512x512, jpackage on Linux and the hicolor theme icon
#   packaging/icons/brisa.ico   16-256, jpackage on Windows
#   packaging/icons/brisa.icns  128-1024, jpackage on macOS (written by scripts/Icns.java)
#   src/main/resources/dev/brisa/icons/app-{16,32,64,128,256}.png   the window icons
#
# Run it after changing the SVG and commit the results: the build does not regenerate them, so it
# needs neither ImageMagick nor a renderer. Needs ImageMagick 7 (`magick`) and a JDK; rsvg-convert
# (librsvg) is used when present.
#
# rsvg-convert draws the SVG when it is installed. Without it, ImageMagick's own renderer (MSVG)
# is used: it draws no strokes and no gradient fills, which is why branding/brisa.svg is made of
# filled shapes only. Keep it that way, or install rsvg-convert.
#
# Usage: scripts/make-icons.sh
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
svg="$root/branding/brisa.svg"
icons="$root/packaging/icons"
window="$root/src/main/resources/dev/brisa/icons"
[ -f "$svg" ] || { echo "no $svg" >&2; exit 1; }
command -v magick >/dev/null || { echo "ImageMagick 7 (magick) is required" >&2; exit 1; }

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$icons" "$window"

# One 1024 px master, rendered at 2x the SVG's 512 px canvas, and every size scaled down from it.
# -strip and no date chunks: the same SVG gives byte-identical PNGs, so a re-run makes no diff.
png() { magick "$work/master.png" -resize "$1x$1" -strip -define png:exclude-chunks=date,time "PNG32:$2"; }
if command -v rsvg-convert >/dev/null; then
    rsvg-convert --width 1024 --height 1024 --format png --output "$work/master.png" "$svg"
else
    echo "rsvg-convert not found (librsvg2-bin); using ImageMagick's MSVG renderer" >&2
    magick -background none -density 192 "msvg:$svg" -resize 1024x1024 "PNG32:$work/master.png"
fi

# A renderer that drops what it cannot draw still writes a PNG, so look at it: the middle half of
# an icon is its mark, and one flat color there means the mark is missing.
spread="$(magick "$work/master.png" -gravity center -crop 50%x50%+0+0 +repage \
    -format '%[fx:standard_deviation]' info:)"
if awk -v s="$spread" 'BEGIN { exit !(s < 0.01) }'; then
    echo "the rendered icon is one flat color in the middle: $svg drew no mark" >&2
    exit 1
fi

png 512 "$icons/brisa.png"
for size in 16 32 64 128 256; do
    png "$size" "$window/app-$size.png"
done

for size in 16 24 32 48 64 128 256; do
    png "$size" "$work/ico-$size.png"
done
magick "$work"/ico-{16,24,32,48,64,128,256}.png "$icons/brisa.ico"

for size in 128 256 512 1024; do
    png "$size" "$work/icns-$size.png"
done
java "$root/scripts/Icns.java" "$icons/brisa.icns" \
    "ic07=$work/icns-128.png" "ic08=$work/icns-256.png" \
    "ic09=$work/icns-512.png" "ic10=$work/icns-1024.png"

ls -l "$icons" "$window"
