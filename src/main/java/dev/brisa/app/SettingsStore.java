package dev.brisa.app;

import dev.brisa.domain.UnitSystem;
import dev.brisa.ui.HourCycle;
import dev.brisa.ui.forecast.DetailTile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/// Reads and writes [Settings] as JSON. Unknown or missing values fall back to the
/// defaults one by one, so a newer or hand-edited file never loses the other settings.
public final class SettingsStore {

    private static final System.Logger LOG = System.getLogger(SettingsStore.class.getName());
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Path file;
    private final Settings defaults;

    public SettingsStore(Path file, Settings defaults) {
        this.file = Objects.requireNonNull(file);
        this.defaults = Objects.requireNonNull(defaults);
    }

    public Settings load() {
        JsonNode root;
        try {
            root = MAPPER.readTree(Files.readString(file, StandardCharsets.UTF_8));
        } catch (NoSuchFileException e) {
            return defaults;
        } catch (IOException | JacksonException e) {
            LOG.log(Level.WARNING, "Could not read settings, using defaults: " + e.getMessage());
            return defaults;
        }
        return new Settings(
            enumValue(root, "units", UnitSystem.class, defaults.units()),
            enumValue(root, "theme", ThemeFamily.class, defaults.theme()),
            enumValue(root, "appearance", Appearance.class, defaults.appearance()),
            enumValue(root, "hourCycle", HourCycle.class, defaults.hourCycle()),
            root.path("reduceMotion").asBoolean(defaults.reduceMotion()),
            root.path("integratedTitleBar").asBoolean(defaults.integratedTitleBar()),
            root.path("trayIcon").asBoolean(defaults.trayIcon()),
            root.path("closeToTray").asBoolean(defaults.closeToTray()),
            hiddenTiles(root, defaults.hiddenTiles()),
            root.path("showDayDetail").asBoolean(defaults.showDayDetail()));
    }

    public void save(Settings settings) throws IOException {
        var root = MAPPER.createObjectNode();
        root.put("units", settings.units().name());
        root.put("theme", settings.theme().name());
        root.put("appearance", settings.appearance().name());
        root.put("hourCycle", settings.hourCycle().name());
        root.put("reduceMotion", settings.reduceMotion());
        root.put("integratedTitleBar", settings.integratedTitleBar());
        root.put("trayIcon", settings.trayIcon());
        root.put("closeToTray", settings.closeToTray());
        var hidden = root.putArray("hiddenTiles");
        // In the tiles' own order, so the file doesn't reshuffle between saves.
        for (var tile : DetailTile.values()) {
            if (settings.hiddenTiles().contains(tile)) {
                hidden.add(tile.name());
            }
        }
        root.put("showDayDetail", settings.showDayDetail());

        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            Files.writeString(tmp, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root),
                StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /// The hidden tiles; names this version doesn't know (a tile from a newer one) are skipped.
    private static Set<DetailTile> hiddenTiles(JsonNode root, Set<DetailTile> fallback) {
        var node = root.path("hiddenTiles");
        if (!node.isArray()) {
            return fallback;
        }
        var hidden = EnumSet.noneOf(DetailTile.class);
        for (var element : node.values()) {
            for (var tile : DetailTile.values()) {
                if (tile.name().equals(element.asString(""))) {
                    hidden.add(tile);
                }
            }
        }
        return hidden;
    }

    private static <E extends Enum<E>> E enumValue(JsonNode root, String field, Class<E> type, E fallback) {
        String name = root.path(field).asString("");
        for (E value : type.getEnumConstants()) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return fallback;
    }
}
