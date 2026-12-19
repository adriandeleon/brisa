#!/usr/bin/env bash
# Turns jpackage's app image into the native one: the GraalVM executable (the pom's `native`
# profile, JavaFX linked in by StaticFX) in place of jpackage's launcher, and the JDK libraries the
# native image build left beside it (AWT, which the Windows and macOS tray use) beside it. The Java
# runtime goes; nothing runs it. Mirada's script, without the codecs.
#
# jpackage's image stays the container because the installers are made from it (--app-image): its
# .jpackage.xml, the launcher's name and the menu entries are what build-installers.sh's deb, rpm,
# msi and zip carry. Only what is inside changes.
#
#   Linux    bin/Brisa,              bin/*.so
#   macOS    Contents/MacOS/Brisa,   Contents/MacOS/*.dylib
#   Windows  Brisa.exe,              *.dll, and the Visual C++ runtime
#
# Exits at once without a native executable, so a plain -Pdist (the JVM image) is untouched.
#
# Usage: native-app-image.sh <app-image> <dir-holding-the-native-build> [name]
set -euo pipefail

image="${1:?app image required}"
build="${2:?native build directory required}"
name="${3:-Brisa}"

shopt -s nullglob
case "$(uname -s)" in
    Darwin)
        exe="$build/brisa"; libs=("$build"/*.dylib)
        bin="$image/Contents/MacOS"; launcher="$bin/$name"
        runtime="$image/Contents/runtime"
        ;;
    Linux)
        exe="$build/brisa"; libs=("$build"/*.so)
        bin="$image/bin"; launcher="$bin/$name"
        runtime="$image/lib/runtime"
        ;;
    *)
        exe="$build/brisa.exe"; libs=("$build"/*.dll)
        bin="$image"; launcher="$bin/$name.exe"
        runtime="$image/runtime"
        ;;
esac
shopt -u nullglob

[ -f "$exe" ] || { echo "[native] no native executable at $exe; the image stays a JVM one"; exit 0; }
[ -d "$bin" ] || { echo "[native] no app image at $image" >&2; exit 1; }

# Not optional on Windows and macOS, where the tray is AWT's: without libawt it fails, and only when
# someone turns it on. Linux's tray is D-Bus, but its AWT libraries travel too, as the build left them.
[ "${#libs[@]}" -gt 0 ] || { echo "[native] no JDK libraries beside $exe" >&2; exit 1; }

# jpackage's launcher and its helper library go with the runtime they start.
rm -f "$launcher" "$bin/libapplauncher.dylib" "$image/lib/libapplauncher.so"
cp "$exe" "$launcher"
chmod 755 "$launcher"
cp "${libs[@]}" "$bin/"
rm -rf "$runtime"

# Windows: the Visual C++ runtime, beside the executable. The executable and AWT's DLLs import
# vcruntime140.dll (msvcp140.dll and vcruntime140_1.dll too), which Windows does not include; GitHub's
# runners have it installed, a clean Windows does not (Mirada's 0.2.0 MSI failed to start there,
# STATUS_DLL_NOT_FOUND). Visual Studio's redistributable folder holds the copies Microsoft lets an
# application carry: the newest installed toolset's, or BRISA_VC_REDIST's.
case "$(uname -s)" in
    Darwin | Linux) ;;
    *)
        crt="${BRISA_VC_REDIST:-}"
        if [ -z "$crt" ]; then
            vswhere="/c/Program Files (x86)/Microsoft Visual Studio/Installer/vswhere.exe"
            vs="$("$vswhere" -latest -products '*' -property installationPath | tr -d '\r')"
            crt="$(ls -d "$(cygpath -u "$vs")"/VC/Redist/MSVC/*/x64/Microsoft.VC14*.CRT | sort -V | tail -1)"
        fi
        for dll in vcruntime140.dll vcruntime140_1.dll msvcp140.dll; do
            [ -f "$crt/$dll" ] || { echo "[native] no $dll in $crt" >&2; exit 1; }
            cp "$crt/$dll" "$bin/"
        done
        echo "[native] the Visual C++ runtime from $crt"
        # The JDK that built the image runs the check (JAVA_HOME, as setup-graalvm sets it), else PATH's.
        java="$(command -v java || true)"
        [ -n "${JAVA_HOME:-}" ] && java="$(cygpath -u "$JAVA_HOME")/bin/java"
        "$java" "$(dirname "$0")/CheckWindowsDlls.java" "$image"
        ;;
esac

echo "[native] $launcher is the native image, with ${#libs[@]} JDK libraries beside it"
du -sh "$image" | sed 's/^/[native] image: /'
