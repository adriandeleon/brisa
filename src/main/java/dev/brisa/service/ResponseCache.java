package dev.brisa.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/// Stores raw API responses on disk, one file per key, with the save time
/// recorded as the file's modification time.
///
/// Raw responses (rather than parsed objects) are cached so the cache format never
/// drifts from the parser and unit changes don't require refetching.
public final class ResponseCache {

    private static final Pattern SAFE_KEY = Pattern.compile("[A-Za-z0-9._-]+");

    private final Path dir;
    private final Clock clock;

    public ResponseCache(Path dir, Clock clock) {
        this.dir = Objects.requireNonNull(dir);
        this.clock = Objects.requireNonNull(clock);
    }

    public record Entry(String body, Instant savedAt) {}

    public Optional<Entry> read(String key) {
        Path file = file(key);
        try {
            String body = Files.readString(file, StandardCharsets.UTF_8);
            Instant savedAt = Files.getLastModifiedTime(file).toInstant();
            return Optional.of(new Entry(body, savedAt));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            // Unreadable cache is treated as a miss; the next write replaces it.
            return Optional.empty();
        }
    }

    /// Writes atomically where the file system supports it, so a crash never leaves a half-written entry.
    public void write(String key, String body) throws IOException {
        Files.createDirectories(dir);
        Path target = file(key);
        Path tmp = Files.createTempFile(dir, key, ".tmp");
        try {
            Files.writeString(tmp, body, StandardCharsets.UTF_8);
            Files.setLastModifiedTime(tmp, FileTime.from(clock.instant()));
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(file(key));
        } catch (IOException ignored) {
            // Best effort.
        }
    }

    private Path file(String key) {
        if (!SAFE_KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Unsafe cache key: " + key);
        }
        return dir.resolve(key + ".json");
    }
}
