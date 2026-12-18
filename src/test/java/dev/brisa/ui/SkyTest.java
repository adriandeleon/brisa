package dev.brisa.ui;

import dev.brisa.domain.Condition;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyTest {

    /// Every class Sky can produce must have a rule in brisa.css, or the hero renders without a background.
    @ParameterizedTest
    @EnumSource(Condition.class)
    void everyConditionHasDayAndNightRules(Condition condition) throws IOException {
        String css;
        try (InputStream in = Objects.requireNonNull(Sky.class.getResourceAsStream("brisa.css"))) {
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (boolean day : new boolean[]{true, false}) {
            String cls = Sky.styleClass(condition, day);
            assertTrue(css.contains("." + cls + " "), "missing CSS rule for " + cls);
        }
    }
}
