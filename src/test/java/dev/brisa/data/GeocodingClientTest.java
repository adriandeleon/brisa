package dev.brisa.data;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeocodingClientTest {

    @Test
    void encodesQueryAndLanguage() {
        var uri = new GeocodingClient(_ -> null).uri("  São Paulo ", 5, Locale.of("pt", "BR")).toString();
        assertEquals("https://geocoding-api.open-meteo.com/v1/search?name=S%C3%A3o+Paulo&count=5&language=pt&format=json", uri);
    }

    @Test
    void parsesResults() throws Exception {
        var client = new GeocodingClient(_ -> new HttpTransport.Response(200, Fixtures.read("geocoding-madrid.json")));

        var results = client.search("Madrid", 10, Locale.ENGLISH);

        assertEquals(10, results.size());
        var first = results.getFirst();
        assertEquals(3117735, first.id());
        assertEquals("Spain", first.country());
        assertEquals(ZoneId.of("Europe/Madrid"), first.zone());
        assertEquals("Spain", first.subtitle(), "region equal to name is not repeated");
        assertEquals("Iowa, United States", results.get(3).subtitle());
    }

    @Test
    void noResultsIsEmptyList() throws Exception {
        var client = new GeocodingClient(_ -> new HttpTransport.Response(200, Fixtures.read("geocoding-empty.json")));
        assertTrue(client.search("Qxzzyvq", 10, Locale.ENGLISH).isEmpty());
    }

    @Test
    void shortQueriesSkipTheNetwork() throws Exception {
        var calls = new AtomicInteger();
        var client = new GeocodingClient(_ -> {
            calls.incrementAndGet();
            return new HttpTransport.Response(200, "{}");
        });

        assertTrue(client.search(" M ", 10, Locale.ENGLISH).isEmpty());
        assertTrue(client.search(null, 10, Locale.ENGLISH).isEmpty());
        assertEquals(0, calls.get());
    }
}
