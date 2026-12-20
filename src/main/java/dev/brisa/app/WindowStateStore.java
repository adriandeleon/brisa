package dev.brisa.app;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Optional;

/// Reads and writes [WindowState] as JSON, in a file of its own: it is state rather
/// than a preference, and is written once on quitting instead of on every change.
final class WindowStateStore {

    private static final System.Logger LOG = System.getLogger(WindowStateStore.class.getName());
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Path file;

    WindowStateStore(Path file) {
        this.file = Objects.requireNonNull(file);
    }

    /// The saved state, or empty if there is none or it can't be read.
    Optional<WindowState> load() {
        try {
            var root = MAPPER.readTree(Files.readString(file, StandardCharsets.UTF_8));
            return Optional.of(new WindowState(
                root.path("x").asDouble(Double.NaN),
                root.path("y").asDouble(Double.NaN),
                root.path("width").asDouble(Double.NaN),
                root.path("height").asDouble(Double.NaN),
                root.path("maximized").asBoolean(false)));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            LOG.log(Level.WARNING, "Ignoring unreadable window state: " + e.getMessage());
            return Optional.empty();
        }
    }

    void save(WindowState state) throws IOException {
        var root = MAPPER.createObjectNode();
        root.put("x", state.x());
        root.put("y", state.y());
        root.put("width", state.width());
        root.put("height", state.height());
        root.put("maximized", state.maximized());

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
}
