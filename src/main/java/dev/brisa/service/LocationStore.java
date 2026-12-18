package dev.brisa.service;

import dev.brisa.domain.Location;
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
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// Persists the user's saved locations and current selection as JSON.
///
/// A file that can't be read is moved aside to `<name>.corrupt` rather than
/// silently overwritten, so the user's list can be recovered by hand.
public final class LocationStore {

    private static final System.Logger LOG = System.getLogger(LocationStore.class.getName());
    private static final int VERSION = 1;
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Path file;

    public LocationStore(Path file) {
        this.file = Objects.requireNonNull(file);
    }

    /// @param selected index into `locations`, or -1 for none
    public record Saved(List<Location> locations, int selected) {

        public static final Saved EMPTY = new Saved(List.of(), -1);

        public Saved {
            locations = List.copyOf(locations);
            if (selected < -1 || selected >= locations.size()) {
                selected = locations.isEmpty() ? -1 : 0;
            }
        }
    }

    public Saved load() {
        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            return Saved.EMPTY;
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not read " + file + ": " + e.getMessage());
            return Saved.EMPTY;
        }
        try {
            return parse(json);
        } catch (JacksonException | IllegalArgumentException | DateTimeException e) {
            LOG.log(Level.WARNING, "Saved locations are unreadable; moving aside: " + e.getMessage());
            quarantine();
            return Saved.EMPTY;
        }
    }

    public void save(Saved saved) throws IOException {
        var root = MAPPER.createObjectNode();
        root.put("version", VERSION);
        root.put("selected", saved.selected());
        var list = MAPPER.createArrayNode();
        for (var l : saved.locations()) {
            var node = MAPPER.createObjectNode();
            node.put("id", l.id());
            node.put("name", l.name());
            node.put("region", l.region());
            node.put("country", l.country());
            node.put("countryCode", l.countryCode());
            node.put("latitude", l.latitude());
            node.put("longitude", l.longitude());
            node.put("timezone", l.zone().getId());
            list.add(node);
        }
        root.set("locations", list);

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

    private static Saved parse(String json) {
        JsonNode root = MAPPER.readTree(json);
        if (!root.isObject()) {
            throw new IllegalArgumentException("Expected a JSON object");
        }
        var locations = new ArrayList<Location>();
        for (JsonNode n : root.path("locations").values()) {
            if (!n.path("latitude").isNumber() || !n.path("longitude").isNumber() || !n.path("name").isString()) {
                throw new IllegalArgumentException("Incomplete location entry: " + n);
            }
            locations.add(new Location(
                n.path("id").asLong(0),
                n.path("name").stringValue(),
                n.path("region").asString(""),
                n.path("country").asString(""),
                n.path("countryCode").asString(""),
                n.path("latitude").doubleValue(),
                n.path("longitude").doubleValue(),
                ZoneId.of(n.path("timezone").asString("UTC"))));
        }
        return new Saved(locations, root.path("selected").asInt(-1));
    }

    private void quarantine() {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not move aside " + file + ": " + e.getMessage());
        }
    }
}
