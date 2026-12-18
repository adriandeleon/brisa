package dev.brisa.tray;

import org.freedesktop.dbus.Tuple;
import org.freedesktop.dbus.annotations.Position;

/// A two-value dbusmenu return. It must be generic: dbus-java derives the D-Bus
/// signature from the method's generic return type, and a non-generic Tuple subclass
/// makes the whole object non-exportable.
public final class MenuPair<A, B> extends Tuple {

    @Position(0)
    public final A first;

    @Position(1)
    public final B second;

    public MenuPair(A first, B second) {
        this.first = first;
        this.second = second;
    }
}
