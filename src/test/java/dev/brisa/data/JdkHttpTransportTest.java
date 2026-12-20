package dev.brisa.data;

import dev.brisa.util.AppVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JdkHttpTransportTest {

    @Test
    void userAgentCarriesTheAppVersion() {
        assertEquals("Brisa/" + AppVersion.current() + " (desktop weather app)", JdkHttpTransport.USER_AGENT);
    }
}
