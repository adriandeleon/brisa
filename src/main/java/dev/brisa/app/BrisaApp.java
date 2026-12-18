package dev.brisa.app;

import dev.brisa.ui.shell.AppShell;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/// Application entry point.
public final class BrisaApp extends Application {

    private static final double DEFAULT_WIDTH = 1120;
    private static final double DEFAULT_HEIGHT = 760;

    @Override
    public void start(Stage stage) {
        var themes = new ThemeController();
        var shell = new AppShell(themes);

        var scene = new Scene(shell, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        stage.setTitle("Brisa");
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(BrisaApp.class, args);
    }
}
