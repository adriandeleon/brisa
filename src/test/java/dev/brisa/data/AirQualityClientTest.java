package dev.brisa.data;

import dev.brisa.domain.AqiCategory;
import org.junit.jupiter.api.Test;

import static dev.brisa.data.Fixtures.MADRID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirQualityClientTest {

    @Test
    void buildsRequest() {
        var uri = new AirQualityClient(_ -> null).uri(MADRID).toString();
        assertTrue(uri.startsWith("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=40.4165"), uri);
        assertTrue(uri.contains("current=" + AirQualityClient.CURRENT));
    }

    @Test
    void parsesRecordedResponseWithGaps() throws Exception {
        var aq = AirQualityClient.parse(Fixtures.read("air-quality-madrid.json"));

        assertEquals(45, aq.usAqi());
        assertEquals(19, aq.europeanAqi());
        assertEquals(3.8, aq.pm25());
        assertEquals(AqiCategory.GOOD, aq.category());
        assertEquals(120, aq.hourly().size());

        long gaps = aq.hourly().stream().filter(r -> Double.isNaN(r.usAqi())).count();
        assertEquals(9, gaps, "nulls in the hourly series are kept as NaN, not dropped");
    }
}
