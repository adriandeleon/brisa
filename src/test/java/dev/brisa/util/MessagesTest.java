package dev.brisa.util;

import dev.brisa.app.Appearance;
import dev.brisa.domain.AqiCategory;
import dev.brisa.domain.Compass;
import dev.brisa.domain.TemperatureMode;
import dev.brisa.domain.TemperatureUnit;
import dev.brisa.domain.WeatherCode;
import dev.brisa.ui.HourCycle;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Keeps `messages.properties` and the code in step.
class MessagesTest {

    private static final Path SOURCES = Path.of("src/main/java");
    /// `Messages.get("key")` / `Messages.format("key"`, with the key as a literal.
    private static final Pattern LITERAL = Pattern.compile("Messages\\.(get|format)\\(\\s*\"([A-Za-z0-9_.]+)\"(?!\\s*\\+)");
    /// `Messages.format(cond ? "a" : "b"`: both keys.
    private static final Pattern CHOICE = Pattern.compile(
        "Messages\\.(get|format)\\(\\s*[^\";]+?\\?\\s*\"([A-Za-z0-9_.]+)\"\\s*:\\s*\"([A-Za-z0-9_.]+)\"");
    /// `Messages.get("prefix." + …)`: keys built at run time from a prefix.
    private static final Pattern PREFIX = Pattern.compile("Messages\\.(get|format)\\(\\s*\"([A-Za-z0-9_.]+\\.)\"\\s*\\+");

    private record Use(String key, boolean formatted) {}

    private static List<Use> uses(Pattern pattern, int... groups) throws IOException {
        var uses = new ArrayList<Use>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (var file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                var matcher = pattern.matcher(Files.readString(file));
                while (matcher.find()) {
                    for (int group : groups) {
                        uses.add(new Use(matcher.group(group), matcher.group(1).equals("format")));
                    }
                }
            }
        }
        return uses;
    }

    private static List<Use> literalUses() throws IOException {
        var all = new ArrayList<>(uses(LITERAL, 2));
        all.addAll(uses(CHOICE, 2, 3));
        return all;
    }

    private static Properties bundle() throws IOException {
        var properties = new Properties();
        try (var in = Objects.requireNonNull(Messages.class.getResourceAsStream("/dev/brisa/i18n/messages.properties"))) {
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    @Test
    void everyKeyInTheCodeIsDefined() throws IOException {
        var missing = new TreeSet<String>();
        for (var use : literalUses()) {
            if (!Messages.has(use.key())) {
                missing.add(use.key());
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void everyDefinedKeyIsUsed() throws IOException {
        var used = new TreeSet<String>();
        literalUses().forEach(u -> used.add(u.key()));
        var prefixes = uses(PREFIX, 2).stream().map(Use::key).toList();
        var unused = new TreeSet<String>();
        for (var key : bundle().stringPropertyNames()) {
            if (!used.contains(key) && prefixes.stream().noneMatch(key::startsWith)) {
                unused.add(key);
            }
        }
        assertEquals(Set.of(), unused);
    }

    @Test
    void keysBuiltAtRunTimeExist() {
        for (var code : WeatherCode.values()) {
            assertFalse(code.label().startsWith("weather.code."), code.name());
        }
        for (var category : AqiCategory.values()) {
            assertFalse(category.label().startsWith("aqi."), category.name());
        }
        for (var appearance : Appearance.values()) {
            assertFalse(appearance.displayName().startsWith("appearance."), appearance.name());
        }
        for (var cycle : HourCycle.values()) {
            assertFalse(cycle.displayName().startsWith("hourCycle."), cycle.name());
        }
        for (var mode : TemperatureMode.values()) {
            assertFalse(mode.displayName().startsWith("temperatureMode."), mode.name());
        }
        for (var unit : TemperatureUnit.values()) {
            assertFalse(unit.displayName().startsWith("temperatureUnit."), unit.name());
        }
        for (int degrees = 0; degrees < 360; degrees += 45) {
            assertFalse(Compass.point(degrees).startsWith("compass."), Integer.toString(degrees));
        }
    }

    /// `format` values are MessageFormat patterns (apostrophes doubled); `get` values are
    /// plain text, so they must not look like patterns.
    @Test
    void patternsParseAndPlainTextHasNoPlaceholders() throws IOException {
        var bundle = bundle();
        for (var use : literalUses()) {
            String value = bundle.getProperty(use.key());
            if (value == null) {
                continue; // reported by everyKeyInTheCodeIsDefined
            }
            if (use.formatted()) {
                var format = new MessageFormat(value);
                assertTrue(value.contains("{0}"), use.key() + " has no placeholder; read it with get()");
                // Arguments arrive formatted (see Messages): typed formats would use the wrong locale.
                assertFalse(value.matches("(?s).*\\{\\d+,.*"), use.key() + " uses a typed placeholder like {0,number}");
                // A lone apostrophe would quote the rest of the pattern away.
                assertEquals(value.replace("''", "'"), format.format(placeholders(format)),
                    use.key() + " loses text when formatted: check its apostrophes");
            } else {
                assertFalse(value.matches(".*\\{\\d+}.*"), use.key() + " has a placeholder; read it with format()");
                assertFalse(value.contains("''"), use.key() + " doubles an apostrophe but is plain text");
            }
        }
    }

    /// Arguments that format back to their own placeholders.
    private static Object[] placeholders(MessageFormat format) {
        int count = format.getFormatsByArgumentIndex().length;
        var args = new Object[count];
        for (int i = 0; i < count; i++) {
            args[i] = "{" + i + "}";
        }
        return args;
    }

    @Test
    void missingKeyShowsTheKey() {
        assertEquals("no.such.key", Messages.get("no.such.key"));
        assertNotEquals("tile.uv", Messages.get("tile.uv"));
        assertEquals("Today's max: 7.", Messages.format("tile.uv.max", "7"));
    }
}
