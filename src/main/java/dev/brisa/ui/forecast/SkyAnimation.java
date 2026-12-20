package dev.brisa.ui.forecast;

import dev.brisa.domain.Condition;
import javafx.animation.AnimationTimer;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ObservableValue;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Random;

/// Decorative weather layer drawn behind the hero: drifting clouds, rain, snow,
/// lightning, fog, a soft sun glow or twinkling stars.
///
/// Animates only while animation is enabled and the sky can be seen (window showing and
/// not minimized, hero scrolled into view); otherwise a single still frame is drawn, so
/// "reduce motion" keeps the atmosphere without movement.
///
/// Frames are capped at [#FRAME_NANOS] (about 30 fps), whatever the display's refresh
/// rate: plenty for slow drifting particles, and half or less of the work on fast screens.
final class SkyAnimation extends Region {

    private static final double CORNER_RADIUS = 16;
    private static final double MAX_FRAME_SECONDS = 0.05;
    private static final long FRAME_NANOS = 33_000_000;
    /// Proportional gradients follow the bounds of the shape they fill, so one paint
    /// serves every puff of every cloud instead of a new gradient per puff per frame.
    private static final RadialGradient SUN_GLOW = proportionalGlow(
        new Stop(0, Color.rgb(255, 244, 214, 0.45)),
        new Stop(0.4, Color.rgb(255, 236, 190, 0.15)),
        new Stop(1, Color.rgb(255, 236, 190, 0)));

    private final Canvas canvas = new Canvas();
    private final Rectangle clip = new Rectangle();
    private final AnimationTimer timer;
    /// Held in fields: fluent bindings only stay alive while referenced.
    private final ObservableValue<Boolean> showing;
    private final ObservableValue<Boolean> iconified;

    private Condition condition = Condition.CLEAR;
    private boolean day = true;
    private boolean animated = true;
    private boolean inView = true;
    private boolean running;
    private RadialGradient cloudPaint = cloudGlow(0.14);

    private long lastNanos;
    private double time;

    // Particle state, regenerated on resize or condition change. Positions are in pixels.
    private double[][] drops = new double[0][];   // x, y, speedFactor
    private double[][] flakes = new double[0][];  // x, y, radius, phase
    private double[][] clouds = new double[0][];  // x, y, scale, speed
    private double[][] stars = new double[0][];   // x, y, radius, phase
    private Random random = new Random();
    private double flash;
    private double nextFlash = 3;

    SkyAnimation() {
        getStyleClass().add("sky-animation");
        setMouseTransparent(true);
        clip.setArcWidth(CORNER_RADIUS * 2);
        clip.setArcHeight(CORNER_RADIUS * 2);
        setClip(clip);
        getChildren().add(canvas);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastNanos != 0 && now - lastNanos < FRAME_NANOS) {
                    return;
                }
                double dt = lastNanos == 0 ? 0 : Math.min((now - lastNanos) / 1e9, MAX_FRAME_SECONDS);
                lastNanos = now;
                step(dt);
                draw();
            }
        };

        var window = sceneProperty().flatMap(Scene::windowProperty);
        showing = window.flatMap(Window::showingProperty).orElse(false);
        iconified = window.flatMap(w -> w instanceof Stage stage
            ? stage.iconifiedProperty() : new SimpleBooleanProperty(false)).orElse(false);
        showing.addListener((_, _, _) -> updateTimer());
        iconified.addListener((_, _, _) -> updateTimer());
    }

    void set(Condition condition, boolean isDay) {
        if (condition == this.condition && isDay == this.day) {
            return;
        }
        this.condition = condition;
        this.day = isDay;
        regenerate();
        draw();
    }

    void setAnimated(boolean animated) {
        this.animated = animated;
        updateTimer();
        draw();
    }

    /// Whether the sky is inside the visible part of its scroll pane.
    void setInView(boolean inView) {
        if (inView != this.inView) {
            this.inView = inView;
            updateTimer();
        }
    }

    private void updateTimer() {
        boolean run = animated && inView && showing.getValue() && !iconified.getValue();
        if (run && !running) {
            lastNanos = 0;
            timer.start();
        } else if (!run) {
            timer.stop();
        }
        running = run;
    }

    /// Whether the sky is animating now (for tests).
    boolean isRunning() {
        return running;
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        if (w != canvas.getWidth() || h != canvas.getHeight()) {
            canvas.setWidth(w);
            canvas.setHeight(h);
            clip.setWidth(w);
            clip.setHeight(h);
            regenerate();
            draw();
        }
    }

    // ---- particles ----------------------------------------------------------

    private void regenerate() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        // Fixed seed: the still frame looks the same every time.
        random = new Random(condition.ordinal() * 31L + (day ? 1 : 0));
        cloudPaint = cloudGlow(cloudAlpha());

        int dropCount = switch (condition) {
            case DRIZZLE -> 50;
            case RAIN, FREEZING_RAIN -> 130;
            case THUNDERSTORM -> 150;
            default -> 0;
        };
        drops = new double[dropCount][];
        for (int i = 0; i < dropCount; i++) {
            drops[i] = new double[]{random.nextDouble() * (w + h * 0.2) - h * 0.2, random.nextDouble() * h,
                0.8 + random.nextDouble() * 0.4};
        }

        int flakeCount = condition == Condition.SNOW ? 90 : 0;
        flakes = new double[flakeCount][];
        for (int i = 0; i < flakeCount; i++) {
            flakes[i] = new double[]{random.nextDouble() * w, random.nextDouble() * h,
                1.2 + random.nextDouble() * 2.3, random.nextDouble() * Math.PI * 2};
        }

        int cloudCount = switch (condition) {
            case CLEAR -> 0;
            case PARTLY_CLOUDY, SNOW -> 3;
            case DRIZZLE, RAIN, FREEZING_RAIN -> 4;
            case THUNDERSTORM -> 5;
            case CLOUDY, UNKNOWN -> 6;
            case FOG -> 5;
        };
        clouds = new double[cloudCount][];
        for (int i = 0; i < cloudCount; i++) {
            double scale = 0.7 + random.nextDouble() * 0.8;
            clouds[i] = new double[]{random.nextDouble() * (w + 300) - 150,
                condition == Condition.FOG ? h * (0.2 + 0.8 * i / Math.max(1, cloudCount - 1)) : random.nextDouble() * h * 0.6,
                scale, 6 + random.nextDouble() * 10};
        }

        boolean showStars = !day && (condition == Condition.CLEAR || condition == Condition.PARTLY_CLOUDY);
        int starCount = showStars ? (condition == Condition.CLEAR ? 70 : 35) : 0;
        stars = new double[starCount][];
        for (int i = 0; i < starCount; i++) {
            stars[i] = new double[]{random.nextDouble() * w, random.nextDouble() * h * 0.75,
                0.6 + random.nextDouble() * 1.1, random.nextDouble() * Math.PI * 2};
        }
        flash = 0;
    }

    private void step(double dt) {
        time += dt;
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double rainSpeed = condition == Condition.DRIZZLE ? 380 : 720;
        for (var d : drops) {
            d[1] += rainSpeed * d[2] * dt;
            d[0] += rainSpeed * d[2] * dt * 0.15;
            if (d[1] > h) {
                d[1] = -20;
                d[0] = random.nextDouble() * (w + h * 0.2) - h * 0.2;
            }
        }
        for (var f : flakes) {
            f[1] += (18 + f[2] * 9) * dt;
            f[0] += Math.sin(time * 0.8 + f[3]) * 14 * dt;
            if (f[1] > h + 4) {
                f[1] = -4;
                f[0] = random.nextDouble() * w;
            }
        }
        for (var c : clouds) {
            c[0] += c[3] * dt;
            if (c[0] > w + 120 * c[2]) {
                c[0] = -260 * c[2];
            }
        }
        if (condition == Condition.THUNDERSTORM) {
            nextFlash -= dt;
            if (nextFlash <= 0) {
                flash = 1;
                nextFlash = 4 + random.nextDouble() * 6;
            }
            flash = Math.max(0, flash - dt * 2.5);
        }
    }

    // ---- drawing --------------------------------------------------------------

    private void draw() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);

        if (day && (condition == Condition.CLEAR || condition == Condition.PARTLY_CLOUDY)) {
            drawSunGlow(g, w);
        }
        for (var s : stars) {
            double alpha = 0.35 + 0.35 * Math.sin(time * 1.5 + s[3]);
            g.setFill(Color.rgb(255, 255, 255, alpha));
            g.fillOval(s[0], s[1], s[2] * 2, s[2] * 2);
        }

        for (var c : clouds) {
            if (condition == Condition.FOG) {
                drawFogBand(g, c, w, cloudAlpha());
            } else {
                drawCloud(g, c[0], c[1], c[2], cloudPaint);
            }
        }

        if (drops.length > 0) {
            double length = condition == Condition.DRIZZLE ? 8 : 16;
            g.setStroke(Color.rgb(255, 255, 255, condition == Condition.DRIZZLE ? 0.35 : 0.45));
            g.setLineWidth(1.2);
            for (var d : drops) {
                g.strokeLine(d[0], d[1], d[0] + length * 0.15, d[1] + length);
            }
        }
        for (var f : flakes) {
            g.setFill(Color.rgb(255, 255, 255, 0.85));
            g.fillOval(f[0] - f[2], f[1] - f[2], f[2] * 2, f[2] * 2);
        }
        if (flash > 0) {
            // Two quick pulses per strike.
            double pulse = flash > 0.6 ? flash : flash * Math.abs(Math.sin(flash * 18));
            g.setFill(Color.rgb(255, 255, 255, 0.35 * pulse));
            g.fillRect(0, 0, w, h);
        }
    }

    private double cloudAlpha() {
        return switch (condition) {
            case FOG -> 0.10;
            case CLOUDY, UNKNOWN -> 0.11;
            default -> day ? 0.14 : 0.09;
        };
    }

    private void drawSunGlow(GraphicsContext g, double w) {
        double radius = 240 * (1 + 0.04 * Math.sin(time * 0.6));
        double cx = w - 120;
        double cy = 40;
        g.setFill(SUN_GLOW);
        g.fillRect(cx - radius, cy - radius, radius * 2, radius * 2);
    }

    private static final double[][] PUFFS =
        {{0, 0, 70}, {55, -22, 60}, {110, 0, 62}, {50, 18, 66}, {-40, 14, 48}, {150, 16, 44}};

    /// A cloud as soft overlapping puffs (radial gradients, so edges fade out).
    private static void drawCloud(GraphicsContext g, double x, double y, double scale, RadialGradient paint) {
        g.setFill(paint);
        for (var p : PUFFS) {
            double cx = x + p[0] * scale;
            double cy = y + p[1] * scale;
            double r = p[2] * scale;
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
        }
    }

    private static RadialGradient cloudGlow(double alpha) {
        return proportionalGlow(
            new Stop(0, Color.rgb(255, 255, 255, alpha)),
            new Stop(0.7, Color.rgb(255, 255, 255, alpha * 0.6)),
            new Stop(1, Color.rgb(255, 255, 255, 0)));
    }

    /// A circular glow filling the bounds of whatever square or circle it paints.
    private static RadialGradient proportionalGlow(Stop... stops) {
        return new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE, stops);
    }

    private static void drawFogBand(GraphicsContext g, double[] band, double w, double alpha) {
        double width = (w * 0.6 + 200) * band[2];
        double height = 46 * band[2];
        double cx = band[0];
        double cy = band[1];
        g.setFill(new RadialGradient(0, 0, cx, cy, width / 2, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(255, 255, 255, alpha * 1.6)),
            new Stop(1, Color.rgb(255, 255, 255, 0))));
        g.fillOval(cx - width / 2, cy - height / 2, width, height);
    }
}
