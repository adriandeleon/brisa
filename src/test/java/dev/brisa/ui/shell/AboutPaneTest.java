package dev.brisa.ui.shell;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AboutPaneTest {

    @Test
    void licenseIsBundled() {
        var text = AboutPane.licenseText();
        assertTrue(text.startsWith("MIT License"), text);
        assertTrue(text.contains("Permission is hereby granted"));
    }

    @Test
    void linksAreHttpsAndAuthorMatchesTheLicense() {
        for (var url : new String[]{AboutPane.HOMEPAGE_URL, AboutPane.REPOSITORY_URL}) {
            assertEquals("https", URI.create(url).getScheme(), url);
        }
        assertTrue(AboutPane.licenseText().contains(AboutPane.AUTHOR),
            "the About author should be the copyright holder in LICENSE");
    }
}
