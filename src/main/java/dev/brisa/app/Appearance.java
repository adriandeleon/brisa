package dev.brisa.app;

/// Whether the app follows the OS color scheme or forces light/dark.
public enum Appearance {

    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark");

    private final String displayName;

    Appearance(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
