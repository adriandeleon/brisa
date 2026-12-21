package dev.brisa.ui.forecast;

import dev.brisa.util.Messages;

/// The detail tiles on the forecast screen, in the order they appear. Each can be
/// switched off in Preferences.
public enum DetailTile {
    FEELS_LIKE,
    UV,
    WIND,
    SUN,
    PRECIPITATION,
    HUMIDITY,
    VISIBILITY,
    PRESSURE,
    AIR_QUALITY;

    /// The tile's title, as shown on the tile and in Preferences.
    public String label() {
        return Messages.get(key());
    }

    String key() {
        return switch (this) {
            case FEELS_LIKE -> "tile.feelsLike";
            case UV -> "tile.uv";
            case WIND -> "tile.wind";
            case SUN -> "tile.sun";
            case PRECIPITATION -> "tile.precipitation";
            case HUMIDITY -> "tile.humidity";
            case VISIBILITY -> "tile.visibility";
            case PRESSURE -> "tile.pressure";
            case AIR_QUALITY -> "tile.airQuality";
        };
    }
}
