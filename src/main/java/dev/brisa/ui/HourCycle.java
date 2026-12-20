package dev.brisa.ui;

import dev.brisa.util.Messages;
import java.util.Locale;

/// Clock format preference.
public enum HourCycle {

    AUTOMATIC,
    H12,
    H24;

    public String displayName() {
        return Messages.get("hourCycle." + name().toLowerCase(Locale.ROOT));
    }
}
