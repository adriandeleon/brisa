package dev.brisa.app;

import dev.brisa.util.Messages;
import java.util.Locale;

/// Whether the app follows the OS color scheme or forces light/dark.
public enum Appearance {

    SYSTEM,
    LIGHT,
    DARK;

    public String displayName() {
        return Messages.get("appearance." + name().toLowerCase(Locale.ROOT));
    }
}
