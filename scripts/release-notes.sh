#!/usr/bin/env bash
# Writes the release notes JReleaser publishes (jreleaser.yml, changelog.external): the install
# instructions in .github/release-notes-header.md, then this version's section of CHANGELOG.md.
#
# A section starts at a "## " heading naming the version (`## [1.2.3] - 2026-11-06`, `## 1.2.3`,
# `## v1.2.3`) and ends at the next "## " heading. Fails when there is none, so a release cannot go
# out with an empty changelog; --allow-missing (dry runs) falls back to the Unreleased section.
#
# The header's `<!-- if NAME -->` / `<!-- if not NAME -->` … `<!-- end -->` blocks are kept or dropped
# by what this release has (each true unless set to false or 0):
#   BRISA_PACKAGES       the Homebrew cask and winget package are published (PACKAGES_TOKEN)
#   BRISA_MAC_SIGNED     the dmgs are Developer ID signed and notarized
#   BRISA_LINUX_SIGNED   the Linux downloads have OpenPGP signatures
#
# Usage: release-notes.sh <version> <out-file> [--allow-missing]
set -euo pipefail

version="${1:?version required}"
out="${2:?output file required}"
allow_missing="${3:-}"
root="$(cd "$(dirname "$0")/.." && pwd)"
changelog="$root/CHANGELOG.md"
[ -f "$changelog" ] || { echo "::error::no CHANGELOG.md"; exit 1; }

section() {
    awk -v v="$1" '
        /^## / {
            if (inside) exit
            h = $0; sub(/^## +\[?v?/, "", h)
            if (index(h, v) == 1 && substr(h, length(v) + 1) ~ /^($|[] ])/) { inside = 1; next }
        }
        inside { print }
    ' "$changelog"
}

body="$(section "$version")"
if [ -z "${body//[[:space:]]/}" ]; then
    if [ "$allow_missing" != "--allow-missing" ]; then
        echo "::error::CHANGELOG.md has no section for $version; add \"## [$version] - $(date +%F)\" and re-tag"
        exit 1
    fi
    echo "::warning::CHANGELOG.md has no section for $version; using Unreleased"
    body="$(section Unreleased)"
fi

mkdir -p "$(dirname "$out")"
{
    flag() { case "${1:-true}" in false | 0) echo 0 ;; *) echo 1 ;; esac; }
    awk -v packages="$(flag "${BRISA_PACKAGES:-}")" \
        -v mac_signed="$(flag "${BRISA_MAC_SIGNED:-}")" \
        -v linux_signed="$(flag "${BRISA_LINUX_SIGNED:-}")" '
        BEGIN { value["packages"] = packages; value["mac-signed"] = mac_signed
                value["linux-signed"] = linux_signed; keep = 1 }
        /^<!-- if (not )?[a-z-]+ -->$/ {
            name = $0; sub(/^<!-- if (not )?/, "", name); sub(/ -->$/, "", name)
            if (!(name in value)) { print "unknown flag in the header: " name > "/dev/stderr"; exit 1 }
            keep = ($0 ~ /^<!-- if not /) ? !value[name] : value[name]
            next
        }
        /^<!-- end -->$/ { keep = 1; next }
        keep { print }
    ' "$root/.github/release-notes-header.md"
    echo "## Changes"
    echo
    printf '%s\n' "$body"
} > "$out"
echo "release notes for $version written to $out"
