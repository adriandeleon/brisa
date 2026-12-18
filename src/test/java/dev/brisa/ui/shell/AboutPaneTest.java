package dev.brisa.ui.shell;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AboutPaneTest {

    @Test
    void licenseIsBundled() {
        var text = AboutPane.licenseText();
        assertTrue(text.startsWith("MIT License"), text);
        assertTrue(text.contains("Permission is hereby granted"));
    }
}
