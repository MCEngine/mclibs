package io.github.mcengine.mclibs.common.central.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CentralEndpointTest {

    @Test
    void valuesAreNormalized() {
        CentralEndpoint endpoint = new CentralEndpoint(" https://central.example.com// ", null, 0);
        assertEquals("https://central.example.com", endpoint.url());
        assertEquals("", endpoint.apiKey());
        assertEquals(1, endpoint.timeoutSeconds());
    }

    @Test
    void theKeyIsNeverPrinted() {
        assertFalse(new CentralEndpoint("https://c.example.com", "mcc_secret", 10).toString().contains("secret"));
    }
}
