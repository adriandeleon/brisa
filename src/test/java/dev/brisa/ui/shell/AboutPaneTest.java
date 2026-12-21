package dev.brisa.ui.shell;

import dev.brisa.ui.Fx;
import dev.brisa.util.AppVersion;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;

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
    void showsTheAppVersion() throws Exception {
        Fx.run(() -> {
            var pane = new AboutPane(_ -> {});
            var version = (Label) pane.getChildren().stream()
                .filter(n -> n.getStyleClass().contains("about-version")).findFirst().orElseThrow();
            assertEquals("Version " + AppVersion.current(), version.getText());
        });
    }

    @Test
    void linksToTheAuthorAndBrisasHomepage() throws Exception {
        Fx.run(() -> {
            var opened = new java.util.ArrayList<String>();
            var pane = new AboutPane(opened::add);
            var author = (Hyperlink) pane.lookup(".about-author");
            var homepage = (Hyperlink) pane.lookup(".about-homepage");

            assertEquals("By Adrián Arturo De León Saldivar", author.getText());
            assertEquals("Brisa's website", homepage.getText());
            author.fire();
            homepage.fire();
            assertEquals(java.util.List.of("https://github.com/adriandeleon", "https://github.com/adriandeleon/brisa"),
                opened);
        });
    }
}
