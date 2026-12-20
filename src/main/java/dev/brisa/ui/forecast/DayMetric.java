package dev.brisa.ui.forecast;

import dev.brisa.util.Messages;
import java.util.Locale;

/// The charts available in the day-detail section.
enum DayMetric {

    TEMPERATURE,
    PRECIPITATION,
    WIND,
    HUMIDITY,
    UV,
    AIR_QUALITY;

    String label() {
        return Messages.get("metric." + name().toLowerCase(Locale.ROOT));
    }
}
