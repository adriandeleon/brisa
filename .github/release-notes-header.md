## Install

<!-- if packages -->
**macOS**: `brew install --cask adriandeleon/tap/brisa`, or download the DMG below (`macos-arm64`
for Apple Silicon, `macos-x64` for Intel), open it and drag Brisa to Applications.
<!-- end -->
<!-- if not packages -->
**macOS**: download the DMG below (`macos-arm64` for Apple Silicon, `macos-x64` for Intel), open it
and drag Brisa to Applications.
<!-- end -->
<!-- if mac-signed -->
The app is signed with a Developer ID and notarized by Apple.
<!-- end -->
<!-- if not mac-signed -->
This release is not signed with an Apple Developer ID yet, so macOS refuses to open it the first
time: open it once, then allow it in System Settings → Privacy & Security → **Open Anyway** (or run
`xattr -dr com.apple.quarantine /Applications/Brisa.app`).
<!-- end -->

<!-- if packages -->
**Windows**: `winget install AdrianDeLeon.Brisa`, or download and run the `windows-x64` MSI.
<!-- end -->
<!-- if not packages -->
**Windows**: download and run the `windows-x64` MSI.
<!-- end -->
To run it without installing, unzip the `windows-x64` ZIP anywhere and start `Brisa.exe`. Neither
is Authenticode signed yet, so SmartScreen may warn on first run (**More info** → **Run anyway**).

**Linux**: the DEB (`sudo apt install ./Brisa-*.deb`) or the RPM (`sudo dnf install
./Brisa-*.rpm`) for your architecture (`linux-x64` or `linux-arm64`). Without root, the `tar.gz`
unpacks to a folder whose `bin/Brisa` starts the app. The tray icon needs a StatusNotifierItem host:
KDE has one, GNOME needs the AppIndicator extension.

Brisa is a GraalVM native executable everywhere but on Intel Macs, which get a bundled Java
runtime: nothing else to install.

Check a download against `checksums_sha256.txt`, or its build provenance with
`gh attestation verify <file> --repo adriandeleon/brisa`.
<!-- if linux-signed -->
Linux downloads are also signed: `gpg --import brisa-signing-key.asc`, then
`gpg --verify <file>.asc <file>`.
<!-- end -->

