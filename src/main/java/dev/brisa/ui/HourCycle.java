package dev.brisa.ui;

/// Clock format preference.
public enum HourCycle {

    AUTOMATIC("Automatic"),
    H12("12-hour"),
    H24("24-hour");

    private final String displayName;

    HourCycle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
