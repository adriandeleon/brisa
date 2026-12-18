package dev.brisa.data;

import java.util.Locale;

/// Formats coordinates for query strings and cache keys (locale-independent, 4 decimals ≈ 11 m).
public final class Coordinates {

    private Coordinates() {}

    public static String format(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }
}
