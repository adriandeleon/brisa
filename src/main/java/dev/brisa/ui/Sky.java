package dev.brisa.ui;

import dev.brisa.domain.Condition;
import javafx.scene.Node;

/// Sky gradient style classes (defined in `brisa.css`), shared by the hero and place cards.
public final class Sky {

    private static final String PREFIX = "sky-";

    private Sky() {}

    public static String styleClass(Condition condition, boolean isDay) {
        return PREFIX + name(condition) + (isDay ? "-day" : "-night");
    }

    /// Replaces any sky class on `node`.
    public static void apply(Node node, Condition condition, boolean isDay) {
        node.getStyleClass().removeIf(c -> c.startsWith(PREFIX));
        node.getStyleClass().add(styleClass(condition, isDay));
    }

    /// Removes any sky class, leaving the node's default background.
    public static void clear(Node node) {
        node.getStyleClass().removeIf(c -> c.startsWith(PREFIX));
    }

    static String name(Condition condition) {
        return switch (condition) {
            case CLEAR -> "clear";
            case PARTLY_CLOUDY -> "partly-cloudy";
            case CLOUDY, UNKNOWN -> "cloudy";
            case FOG -> "fog";
            case DRIZZLE, RAIN, FREEZING_RAIN -> "rain";
            case SNOW -> "snow";
            case THUNDERSTORM -> "storm";
        };
    }
}
