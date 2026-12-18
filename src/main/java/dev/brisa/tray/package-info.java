/// The system tray icon, free of JavaFX: the app hands it rendered pixels, a status
/// line and callbacks, and marshals the callbacks back onto the FX thread itself.
///
/// Linux uses a StatusNotifierItem on the D-Bus session bus ([SniTray]); Windows and
/// macOS use AWT's system tray ([AwtTray]). [Trays#create] picks one and says why
/// when neither is available. The design follows Torrenta's tray.
package dev.brisa.tray;
