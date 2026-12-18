package dev.brisa.tray;

import org.freedesktop.dbus.Struct;
import org.freedesktop.dbus.annotations.Position;

/// One StatusNotifierItem icon pixmap, D-Bus type `(iiay)`: width, height and ARGB32
/// pixels in network byte order.
public final class SniPixmap extends Struct {

    @Position(0)
    public final int width;

    @Position(1)
    public final int height;

    @Position(2)
    public final byte[] data;

    public SniPixmap(int width, int height, byte[] data) {
        this.width = width;
        this.height = height;
        this.data = data;
    }

    static SniPixmap of(TrayImage image) {
        return new SniPixmap(image.width(), image.height(), image.toNetworkOrderBytes());
    }
}
