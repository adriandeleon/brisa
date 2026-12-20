package dev.brisa.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AppVersionTest {

    @Test
    void isThePomVersion() {
        // Set by Surefire from ${project.version} (pom.xml).
        var expected = System.getProperty("brisa.expectedVersion");
        assertNotNull(expected, "run through Maven, which sets brisa.expectedVersion");
        assertEquals(expected, AppVersion.current());
    }
}
