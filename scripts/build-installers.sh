#!/usr/bin/env bash
# Wraps a finished application image into this platform's downloads:
#   macOS   .dmg (hdiutil; Developer ID signed when BRISA_MAC_SIGN_IDENTITY is set)
#   Windows .msi and .zip
#   Linux   .deb, .rpm and .tar.gz
#
# Wraps rather than builds: jpackage's --app-image mode packages exactly the image it is handed, the
# native executable (-Pdist,native) or the JVM image with its AOT cache (-Pdist), with the notices and
# signature already in it. jpackage is host-specific, so each platform builds its own; there is no
# cross-building. Mirada's way, which ships the same kind of native image.
#
# Usage: build-installers.sh <app-image> <app-version> <dest-dir> <icon>
set -euo pipefail

image="${1:?app image required}"
version="${2:?app version required}"
dest="${3:?destination required}"
icon="${4:?icon required}"

[ -d "$image" ] || { echo "no app image at $image" >&2; exit 1; }
[ -f "$icon" ] || { echo "no icon at $icon" >&2; exit 1; }
mkdir -p "$dest"

root="$(cd "$(dirname "$0")/.." && pwd)"
linux="$root/packaging/linux"
license="$root/LICENSE"
app_id=io.github.adriandeleon.Brisa
metainfo="$app_id.metainfo.xml"
description="A desktop weather app with hourly and 10-day forecasts for your places."

common=(--app-image "$image" --name Brisa --app-version "$version" --dest "$dest"
        --vendor "Adrián Arturo De León Saldivar"
        --description "$description"
        # The deb's Homepage, the rpm's URL and the MSI's About link.
        --about-url "https://github.com/adriandeleon/brisa"
        --copyright "Copyright $(date +%Y) Adrián Arturo De León Saldivar"
        --icon "$icon")

build() {
    local type="$1"; shift
    echo "[installers] building $type"
    if jpackage --type "$type" "${common[@]}" "$@"; then
        echo "[installers] $type OK"
    else
        # Named, not swallowed: a release that quietly ships two downloads instead of three is a
        # bug report from whichever platform was missing.
        echo "::error::[installers] $type failed" >&2
        return 1
    fi
}

# jpackage's deb installs /opt/brisa and nothing else. GNOME Software and KDE Discover tie a
# listing to a package by asking which package owns the metainfo file, so the finished deb is unpacked
# and rebuilt with the metainfo, the theme icon and Debian's copyright file as files it owns.
#
# Its dependencies become exactly the given list. jpackage adds every package that owns a library
# any file in the image reaches, by asking the build host's dpkg: for a native image that is the
# whole GTK closure under this host's names (libgtk-3-0t64 alone), which Debian 12 and Ubuntu 22.04
# cannot install (Mirada's lesson).
fix_deb() {
    local deb="$1" deps="$2" work size
    work="$(mktemp -d)"
    dpkg-deb -R "$deb" "$work"
    sed -i "s/^Depends: .*/Depends: $deps/" "$work/DEBIAN/control"
    # The menu entry as a file the package owns, where desktops and dpkg's triggers find it, instead
    # of the xdg-desktop-menu call jpackage's postinst makes and packaging/linux/postinst leaves out.
    # Named as the metainfo's <launchable> names it; jpackage's copy, its tokens filled in.
    install -D -m 644 "$work/opt/brisa/lib/brisa-Brisa.desktop" "$work/usr/share/applications/brisa-Brisa.desktop"
    install -D -m 644 "$linux/$metainfo" "$work/usr/share/metainfo/$metainfo"
    install -D -m 644 "$icon" "$work/usr/share/icons/hicolor/512x512/apps/$app_id.png"
    install -D -m 644 "$resources/copyright" "$work/usr/share/doc/brisa/copyright"
    # The control file's sums and size describe the contents, so they are rewritten to match.
    (cd "$work" && find . -path ./DEBIAN -prune -o -type f -printf '%P\0' | LC_ALL=C sort -z |
        xargs -0 md5sum) > "$work/DEBIAN/md5sums"
    size=$(du -sk --exclude=DEBIAN "$work" | cut -f1)
    sed -i "s/^Installed-Size: .*/Installed-Size: $size/" "$work/DEBIAN/control"
    dpkg-deb --root-owner-group --build "$work" "$deb"
    rm -rf "$work"
}

# The image as it is, for a system without dpkg or rpm or a user without root. The top directory
# carries the version so two can be unpacked side by side; bin/Brisa starts it.
build_tarball() {
    echo "[installers] building tar.gz"
    tar --create --gzip --file "$dest/brisa-$version-linux.tar.gz" --sort=name \
        --owner=0 --group=0 --numeric-owner --mode=go-w \
        --transform "flags=rh;s,^$(basename "$image"),brisa-$version," \
        -C "$(dirname "$image")" "$(basename "$image")"
    echo "[installers] tar.gz OK"
}

case "$(uname -s)" in
    Darwin)
        # hdiutil, not jpackage: jpackage's dmg wants the Java runtime inside the bundle, which the
        # native image no longer has (the Intel build's JVM bundle goes the same way, so both dmgs
        # look alike). The bundle is finished and signed by now (fix-mac-bundle-version.sh,
        # sign-mac-app.sh); this only puts it on a disk image beside a link to /Applications.
        echo "[installers] building dmg"
        staging="$(mktemp -d)"
        cp -R "$image" "$staging/"
        ln -s /Applications "$staging/Applications"
        dmg="$dest/Brisa-$version.dmg"
        # hdiutil fails now and then on GitHub's Mac runners ("Resource busy") and passes when run
        # again (Mirada's lesson).
        for attempt in 1 2 3 4 5; do
            if hdiutil create -volname Brisa -srcfolder "$staging" -fs HFS+ -format UDZO -ov "$dmg"; then
                break
            fi
            [ "$attempt" -lt 5 ] || { echo "::error::[installers] hdiutil failed five times" >&2; exit 1; }
            echo "[installers] hdiutil failed, trying again ($attempt of 5)" >&2
            sleep 10
        done
        rm -rf "$staging"
        echo "[installers] dmg OK"
        # The disk image gets its own signature so Gatekeeper can check it before mounting;
        # release.yml then notarizes and staples it.
        if [ -n "${BRISA_MAC_SIGN_IDENTITY:-}" ]; then
            sign=(codesign --force --timestamp)
            [ -n "${BRISA_MAC_KEYCHAIN:-}" ] && sign+=(--keychain "$BRISA_MAC_KEYCHAIN")
            "${sign[@]}" --sign "$BRISA_MAC_SIGN_IDENTITY" "$dmg"
            codesign --verify --verbose=2 "$dmg"
        fi
        ;;
    Linux)
        # The resource directory overrides two things jpackage would otherwise generate: the desktop
        # entry (it must be named exactly <launcher>.desktop or jpackage ignores it silently), which
        # carries StartupWMClass so a running window matches its launcher; and the icon, since the deb
        # and rpm bundlers ignore --icon and ship a stock 32 px Java icon unless <name>.png is here.
        # The entry's Icon= is that file's path under /opt (APPLICATION_ICON), which works in both
        # packages; only the deb also installs the icon into the hicolor theme (fix_deb).
        resources="$(mktemp -d)"
        trap 'rm -rf "$resources"' EXIT
        cp "$linux/Brisa.desktop" "$resources/"
        cp "$icon" "$resources/Brisa.png"
        # The deb's maintainer scripts, jpackage's own without the desktop-menu commands that fail
        # the install where there is no menu directory (packaging/linux/postinst). Deb only: the rpm
        # keeps jpackage's spec, where a failing %post is a warning, not a failed install.
        cp "$linux/postinst" "$linux/prerm" "$resources/"

        # What the native executable and AWT's libraries link, from `readelf -d` (the native image
        # has JavaFX in it; the JVM image extracts JavaFX's natives at run time, and these cover
        # both). Debian names with the t64 rename as an alternative, so one deb installs on Debian 12
        # and 13 and Ubuntu 22.04 and 24.04; the rpm by shared-library capability. Recheck after a
        # JavaFX or GraalVM upgrade.
        deb_deps="libc6, libgtk-3-0t64 | libgtk-3-0, libglib2.0-0t64 | libglib2.0-0, libgdk-pixbuf-2.0-0"
        deb_deps+=", libcairo2, libpango-1.0-0, libpangoft2-1.0-0, libfontconfig1, libfreetype6"
        deb_deps+=", libgl1, libx11-6, libxext6, libxi6, libxrender1, libxtst6, libxxf86vm1"
        deb_deps+=", libstdc++6, zlib1g"
        rpm_deps="libgtk-3.so.0()(64bit), libGL.so.1()(64bit), libX11.so.6()(64bit)"
        rpm_deps+=", libXxf86vm.so.1()(64bit), libXtst.so.6()(64bit), libpangoft2-1.0.so.0()(64bit)"
        rpm_deps+=", libfontconfig.so.1()(64bit), libfreetype.so.6()(64bit), libstdc++.so.6()(64bit)"

        # Debian's machine-readable copyright format, generated from LICENSE. --license-file alone
        # pastes the file raw under "License:", which reads as "Unknown" to the package tools.
        [ -f "$license" ] || { echo "no LICENSE at $license" >&2; exit 1; }
        {
            echo "Format: https://www.debian.org/doc/packaging-manuals/copyright-format/1.0/"
            echo "Upstream-Name: Brisa"
            echo "Source: https://github.com/adriandeleon/brisa"
            echo
            echo "Files: *"
            echo "Copyright: $(sed -n 's/^Copyright (c) //p' "$license" | head -1)"
            echo "License: MIT"
            echo "Comment: Third-party components and their licences are listed in"
            echo " /opt/brisa/lib/app/NOTICE."
            echo
            echo "License: MIT"
            sed -e '1{/^MIT License$/d;}' "$license" | sed -e '1{/^$/d;}' -e 's/^$/./' -e 's/^/ /'
        } > "$resources/copyright"

        linux_common=(--linux-package-name brisa --linux-shortcut
                      --license-file "$license" --resource-dir "$resources")
        build deb "${linux_common[@]}" \
            --linux-deb-maintainer "adrian.deleon@gmail.com" \
            --linux-package-deps "$deb_deps"
        fix_deb "$(ls "$dest"/brisa_*.deb)" "$deb_deps"
        if command -v rpmbuild >/dev/null 2>&1; then
            build rpm "${linux_common[@]}" \
                --linux-rpm-license-type MIT \
                --linux-package-deps "$rpm_deps"
        else
            echo "::warning::[installers] no rpmbuild here, so no rpm (the release installs it)" >&2
        fi
        build_tarball
        ;;
    *)
        # jpackage takes the Add/Remove Programs icon from the main launcher and stores the whole
        # file in the MSI's Icon table, uncompressed: harmless for its own 100 KB launcher, the whole
        # native image twice over for ours (Mirada's MSI grew from 36 to 110 MB). Its main.wxs reads
        # the file from the JpIcon variable, which overrides.wxi (included first, a stub for exactly
        # this) points at the .ico instead.
        case "$icon" in *.ico) ;; *) echo "::error::[installers] the msi needs an .ico, not '$icon'" >&2; exit 1 ;; esac
        msi_resources="$(mktemp -d)"
        trap 'rm -rf "$msi_resources"' EXIT
        cat > "$msi_resources/overrides.wxi" <<WXI
<?xml version="1.0" encoding="utf-8"?>
<Include xmlns="http://schemas.microsoft.com/wix/2006/wi">
  <?ifdef JpIcon ?><?undef JpIcon ?><?endif?>
  <?define JpIcon = "$(cygpath -w "$icon")" ?>
</Include>
WXI
        # The upgrade UUID makes the next MSI replace this one instead of installing beside it.
        # Generated once; changing it strands every existing install.
        build msi \
            --win-menu \
            --win-menu-group Brisa \
            --win-shortcut \
            --win-dir-chooser \
            --win-per-user-install \
            --win-upgrade-uuid "18237fb8-f1de-4509-8555-b01938c0a075" \
            --resource-dir "$msi_resources"

        # The image as it is, for running without installing: unzip anywhere and start Brisa.exe.
        # jar makes it (every runner's JDK has one; not every runner has zip), -M for no manifest.
        # Maven hands the paths over Windows-style, and dirname does not split on a backslash.
        echo "[installers] building zip"
        unix_image="$(cygpath -u "$image")"
        zip_file="$(cygpath -w "$dest")\\Brisa-$version.zip"
        (cd "$(dirname "$unix_image")" && jar --create --no-manifest --file "$zip_file" "$(basename "$unix_image")")
        echo "[installers] zip OK"
        ;;
esac

echo "[installers] produced:"
ls -la "$dest"
