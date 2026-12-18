package dev.brisa.tray;

import java.util.Objects;

/// What the tray's icon and menu can do. Called on the backend's threads (D-Bus or the
/// AWT event thread): the app must hop to the FX thread itself.
///
/// @param show    bring the window back (clicking the icon, "Show Brisa")
/// @param refresh reload the forecast
/// @param quit    end the app
public record TrayActions(Runnable show, Runnable refresh, Runnable quit) {

    public TrayActions {
        Objects.requireNonNull(show);
        Objects.requireNonNull(refresh);
        Objects.requireNonNull(quit);
    }
}
