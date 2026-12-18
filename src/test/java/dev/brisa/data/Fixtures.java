package dev.brisa.data;

import dev.brisa.domain.Location;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Objects;

/// Recorded Open-Meteo responses (src/test/resources/dev/brisa/data) captured on 2026-12-17.
public final class Fixtures {

    public static final Location MADRID = new Location(3117735, "Madrid", "Madrid", "Spain", "ES",
        40.4165, -3.70256, ZoneId.of("Europe/Madrid"));

    private Fixtures() {}

    public static String read(String name) {
        try (var in = Objects.requireNonNull(Fixtures.class.getResourceAsStream(name), name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
