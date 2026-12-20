package dev.brisa.ui;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/// Runs UI tests on a real FX thread with JavaFX's built-in headless platform:
/// no display, no Monocle, no TestFX, so they run as they are in CI.
public final class Fx {

    private static boolean started;

    private Fx() {}

    /// Starts the toolkit headless, once per test JVM.
    public static synchronized void start() {
        if (started) {
            return;
        }
        // Surefire sets these for the whole JVM (pom.xml); repeated for IDE runs.
        System.setProperty("glass.platform", System.getProperty("glass.platform", "Headless"));
        System.setProperty("prism.order", System.getProperty("prism.order", "sw"));
        var ready = new CompletableFuture<Void>();
        Platform.startup(() -> ready.complete(null));
        Platform.setImplicitExit(false);
        ready.join();
        started = true;
    }

    /// Runs `work` on the FX thread and returns its result, rethrowing its failure.
    public static <T> T call(Callable<T> work) throws Exception {
        start();
        var result = new CompletableFuture<T>();
        Platform.runLater(() -> {
            try {
                result.complete(work.call());
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        });
        try {
            return result.get(10, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw e;
        }
    }

    @FunctionalInterface
    public interface Work {
        void run() throws Exception;
    }

    public static void run(Work work) throws Exception {
        call(() -> {
            work.run();
            return null;
        });
    }
}
