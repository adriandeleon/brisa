/// Brisa — a desktop weather app.
module dev.brisa {
    requires java.net.http;
    requires javafx.controls;
    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.feather;
    requires org.kordamp.ikonli.weathericons;
    requires tools.jackson.databind;

    // The AWT system tray on Windows and macOS. BrisaApp.main keeps AWT headless
    // everywhere else, before any AWT class loads.
    requires java.desktop;

    // The Linux tray: a StatusNotifierItem on the session bus. The transport and the
    // slf4j->JUL bridge are service providers, required explicitly so jlink includes them.
    requires org.freedesktop.dbus;
    requires org.freedesktop.dbus.transport.jre;
    requires org.slf4j.jul;

    exports dev.brisa.app;

    // dbus-java reflects over the exported StatusNotifierItem/dbusmenu objects and structs.
    exports dev.brisa.tray to org.freedesktop.dbus;
    opens dev.brisa.tray to org.freedesktop.dbus;
}
