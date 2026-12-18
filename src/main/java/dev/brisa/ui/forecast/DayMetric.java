package dev.brisa.ui.forecast;

/// The charts available in the day-detail section.
enum DayMetric {

    TEMPERATURE("Temperature"),
    PRECIPITATION("Precipitation"),
    WIND("Wind"),
    HUMIDITY("Humidity"),
    UV("UV"),
    AIR_QUALITY("Air quality");

    private final String label;

    DayMetric(String label) {
        this.label = label;
    }

    String label() {
        return label;
    }
}
