package dev.brisa.ui.shell;

import atlantafx.base.theme.Styles;
import dev.brisa.util.AppVersion;
import dev.brisa.util.Messages;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/// The About dialog: name, version, author, links, credits and the license. "View License" swaps the credits
/// for the full MIT license text (bundled from the project's `LICENSE` file) in place.
final class AboutPane extends VBox {

    static final String LICENSE_RESOURCE = "/dev/brisa/LICENSE";
    static final String AUTHOR = "Adrián Arturo De León Saldivar";
    static final String AUTHOR_HOMEPAGE = "https://github.com/adriandeleon";
    static final String HOMEPAGE = "https://github.com/adriandeleon/brisa";

    private final Consumer<String> openLink;

    AboutPane(Consumer<String> openLink) {
        this.openLink = openLink;
        getStyleClass().add("about");
        showCredits();
    }

    private void showCredits() {
        var name = new Label("Brisa");
        name.getStyleClass().add(Styles.TITLE_2);
        var version = new Label(Messages.format("about.version", AppVersion.current()));
        version.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED, "about-version");
        var tagline = new Label(Messages.get("about.tagline"));
        tagline.getStyleClass().add(Styles.TEXT_MUTED);
        tagline.setWrapText(true);
        var author = new Hyperlink(Messages.format("about.author", AUTHOR));
        author.getStyleClass().add("about-author");
        author.setOnAction(_ -> openLink.accept(AUTHOR_HOMEPAGE));
        var homepage = new Hyperlink(Messages.get("about.homepage"));
        homepage.getStyleClass().add("about-homepage");
        homepage.setOnAction(_ -> openLink.accept(HOMEPAGE));
        var data = new Hyperlink(Messages.get("about.data"));
        data.setOnAction(_ -> openLink.accept("https://open-meteo.com/"));
        var icons = new Label(Messages.get("about.icons"));
        icons.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);

        var license = new Label(Messages.get("about.license"));
        license.getStyleClass().add(Styles.TEXT_SMALL);
        var viewLicense = new Hyperlink(Messages.get("about.viewLicense"));
        viewLicense.setOnAction(_ -> showLicense());
        var licenseRow = new HBox(4, license, viewLicense);
        licenseRow.setAlignment(Pos.CENTER_LEFT);
        licenseRow.getStyleClass().add("about-license");

        getChildren().setAll(name, version, tagline, author, homepage, data, icons, licenseRow);
    }

    private void showLicense() {
        var title = new Label("MIT License");
        title.getStyleClass().add(Styles.TITLE_3);

        var text = new Label(licenseText());
        text.getStyleClass().add("license-text");
        text.setWrapText(true);
        var scroll = new ScrollPane(text);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("license-scroll");
        scroll.setPrefViewportHeight(300);

        var back = new Button(Messages.get("about.back"));
        back.setOnAction(_ -> showCredits());
        back.setDefaultButton(true);

        getChildren().setAll(title, scroll, back);
        back.requestFocus();
    }

    /// The bundled license text.
    static String licenseText() {
        try (InputStream in = AboutPane.class.getResourceAsStream(LICENSE_RESOURCE)) {
            if (in == null) {
                return Messages.get("about.licenseMissing");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
