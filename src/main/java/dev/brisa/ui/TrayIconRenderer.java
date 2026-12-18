package dev.brisa.ui;

import dev.brisa.domain.WeatherCode;
import dev.brisa.tray.TrayImage;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.weathericons.WeatherIcons;

import java.util.ArrayList;
import java.util.List;

/// Draws the tray icon: the current conditions' weather glyph, white with a soft dark
/// outline so it reads on both dark and light panels. Uses JavaFX snapshots, so it
/// must run on the FX thread; the result is plain pixels for the JavaFX-free tray.
public final class TrayIconRenderer {

    /// Panels pick the nearest size; together these cover 1× and 2× scales.
    public static final int[] SIZES = {16, 24, 32, 48};

    private TrayIconRenderer() {}

    public static List<TrayImage> render(WeatherCode code, boolean isDay) {
        return render(WeatherIcon.of(code, isDay));
    }

    /// The app's own mark, for when no place is selected yet.
    public static List<TrayImage> placeholder() {
        return render(WeatherIcons.DAY_CLOUDY);
    }

    static List<TrayImage> render(Ikon ikon) {
        var images = new ArrayList<TrayImage>(SIZES.length);
        for (int size : SIZES) {
            images.add(render(ikon, size));
        }
        return List.copyOf(images);
    }

    private static TrayImage render(Ikon ikon, int size) {
        var icon = new FontIcon(ikon);
        // Weather Icons glyphs sit inside a taller em box; this fills the square well.
        int glyph = Math.round(size * 0.82f);
        icon.setStyle(icon.getStyle() + "; -fx-icon-size: " + glyph + "px; -fx-icon-color: white;");
        icon.setEffect(new DropShadow(Math.max(1.5, size / 12.0), 0, 0, Color.rgb(0, 0, 0, 0.75)));

        var box = new StackPane(icon);
        box.setAlignment(Pos.CENTER);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setStyle("-fx-background-color: transparent;");
        var scene = new Scene(box, size, size, Color.TRANSPARENT);
        box.applyCss();
        box.layout();

        var params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        var image = box.snapshot(params, null);

        // The snapshot can differ by a pixel from the requested size; crop or pad to size.
        int[] argb = new int[size * size];
        var reader = image.getPixelReader();
        int w = (int) Math.min(size, image.getWidth());
        int h = (int) Math.min(size, image.getHeight());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                argb[y * size + x] = reader.getArgb(x, y);
            }
        }
        scene.setRoot(new StackPane()); // release the icon
        return new TrayImage(size, size, argb);
    }
}
