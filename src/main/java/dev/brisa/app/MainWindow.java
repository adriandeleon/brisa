package dev.brisa.app;

import javafx.application.ColorScheme;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.HeaderBar;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;

/// Owns the main stage and its decoration style.
///
/// With the integrated title bar the stage uses [StageStyle#EXTENDED]: the scene
/// fills the whole window and the app's header bar hosts the system window buttons.
/// A stage's style can't change once it has been shown, so switching the setting
/// moves the scene to a fresh stage with the same bounds and closes the old one.
final class MainWindow {

    private static final double MIN_WIDTH = 640;
    private static final double MIN_HEIGHT = 480;
    /// Window and taskbar icons, rendered from branding/brisa.svg by scripts/make-icons.sh.
    private static final List<Image> ICONS = Stream.of(16, 32, 64, 128, 256)
        .map(size -> new Image(Objects.requireNonNull(
            MainWindow.class.getResource("/dev/brisa/icons/app-" + size + ".png")).toExternalForm()))
        .toList();

    private final Scene scene;
    private final ObservableValue<Boolean> dark;
    private final BooleanBinding integrated;
    private Stage stage;
    private BooleanSupplier hideOnClose = () -> false;
    /// The stage's bounds when last neither maximized nor minimized: what to restore next time.
    private Rectangle2D normalBounds;
    private Consumer<Boolean> onStateChanged = _ -> {};
    private boolean restyling;
    private final InvalidationListener trackBounds = _ -> {
        recordNormalBounds();
        if (stage.isShowing() && !restyling) {
            onStateChanged.accept(false);
        }
    };
    private final InvalidationListener trackShowing = _ -> {
        if (!stage.isShowing() && !restyling) {
            onStateChanged.accept(true);
        }
    };

    /// @param integratedSetting the user's preference; ignored where unsupported
    /// @param dark              whether the app theme is dark (tints the window buttons)
    MainWindow(Stage primary, Scene scene, BooleanProperty integratedSetting, ObservableValue<Boolean> dark) {
        this.stage = Objects.requireNonNull(primary);
        this.scene = Objects.requireNonNull(scene);
        this.dark = dark;
        boolean supported = Platform.isSupported(ConditionalFeature.EXTENDED_WINDOW);
        this.integrated = Bindings.createBooleanBinding(() -> supported && integratedSetting.get(),
            integratedSetting);

        // Scene-level preference: drives the system button colors in EXTENDED windows
        // and the default look of any platform-rendered parts of the window.
        scene.getPreferences().colorSchemeProperty().bind(
            Bindings.createObjectBinding(() -> dark.getValue() ? ColorScheme.DARK : ColorScheme.LIGHT, dark));
    }

    /// True while the window draws its controls inside the app's header bar.
    ObservableBooleanValue integratedProperty() {
        return integrated;
    }

    /// Decides, when the user closes the window, whether to hide it (to the tray)
    /// instead of quitting.
    void setHideOnClose(BooleanSupplier hideOnClose) {
        this.hideOnClose = Objects.requireNonNull(hideOnClose);
    }

    /// Called when [#state] changes: with `false` after each move, resize or (un)maximize,
    /// which come in bursts while dragging, and with `true` when the window hides (to the
    /// tray, or as the session ends), when there may be no later chance to save it.
    void setOnStateChanged(Consumer<Boolean> onStateChanged) {
        this.onStateChanged = Objects.requireNonNull(onStateChanged);
    }

    /// Brings the window back from the tray, or from being minimized, to the front.
    void reveal() {
        stage.show();
        stage.setIconified(false);
        stage.toFront();
    }

    /// Shows the window where it was last time, if that is still on a screen, or
    /// centered at the given size.
    void show(Optional<WindowState> saved, double width, double height) {
        configure(stage, integrated.get());
        stage.setScene(scene);
        var screens = Screen.getScreens().stream().map(Screen::getVisualBounds).toList();
        var restored = saved.filter(state -> state.reachableOn(screens));
        if (restored.isPresent()) {
            var bounds = restored.get().bounds();
            stage.setX(bounds.getMinX());
            stage.setY(bounds.getMinY());
            stage.setWidth(bounds.getWidth());
            stage.setHeight(bounds.getHeight());
            normalBounds = bounds;
        } else {
            stage.setWidth(width);
            stage.setHeight(height);
        }
        stage.show();
        restored.filter(WindowState::maximized).ifPresent(_ -> stage.setMaximized(true));
        recordNormalBounds();
        integrated.addListener((_, _, now) -> restyle(now));
    }

    /// The window's position to save on quitting.
    WindowState state() {
        var bounds = normalBounds != null ? normalBounds
            : new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        return new WindowState(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight(),
            stage.isMaximized());
    }

    private void recordNormalBounds() {
        if (stage.isShowing() && !stage.isMaximized() && !stage.isIconified() && !stage.isFullScreen()
            && stage.getWidth() > 0 && stage.getHeight() > 0) {
            normalBounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        }
    }

    private void track(Stage target, boolean on) {
        for (var property : List.of(target.xProperty(), target.yProperty(), target.widthProperty(),
            target.heightProperty(), target.maximizedProperty(), target.iconifiedProperty())) {
            if (on) {
                property.addListener(trackBounds);
            } else {
                property.removeListener(trackBounds);
            }
        }
        if (on) {
            target.showingProperty().addListener(trackShowing);
        } else {
            target.showingProperty().removeListener(trackShowing);
        }
    }

    private void configure(Stage target, boolean extended) {
        target.initStyle(extended ? StageStyle.EXTENDED : StageStyle.DECORATED);
        target.setTitle("Brisa");
        target.getIcons().setAll(ICONS);
        target.setMinWidth(MIN_WIDTH);
        target.setMinHeight(MIN_HEIGHT);
        track(target, true);
        HeaderBar.systemColorSchemeProperty(target).bind(
            Bindings.createObjectBinding(() -> dark.getValue() ? ColorScheme.DARK : ColorScheme.LIGHT, dark));
        target.setOnCloseRequest(e -> {
            if (hideOnClose.getAsBoolean()) {
                e.consume();
                target.hide();
            } else if (!Platform.isImplicitExit()) {
                // A tray icon turns implicit exit off; closing without hiding still quits.
                Platform.exit();
            }
        });
    }

    private void restyle(boolean extended) {
        var old = stage;
        var next = new Stage();
        configure(next, extended);

        boolean maximized = old.isMaximized();
        boolean showing = old.isShowing();
        next.setX(old.getX());
        next.setY(old.getY());
        next.setWidth(old.getWidth());
        next.setHeight(old.getHeight());

        // Closing the old (last) window must not end the app mid-swap.
        boolean implicitExit = Platform.isImplicitExit();
        Platform.setImplicitExit(false);
        restyling = true;
        try {
            old.hide();
            old.setScene(null);
            next.setScene(scene);
            if (showing) { // hidden in the tray stays hidden
                next.show();
                next.setMaximized(maximized);
            }
        } finally {
            Platform.setImplicitExit(implicitExit);
            restyling = false;
        }
        HeaderBar.systemColorSchemeProperty(old).unbind();
        track(old, false);
        stage = next;
    }
}
