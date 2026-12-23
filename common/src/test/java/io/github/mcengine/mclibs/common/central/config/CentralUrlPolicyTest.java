package io.github.mcengine.mclibs.common.central.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CentralUrlPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://central.example.com", "https://central.example.com:8443/base",
            "http://localhost:3000", "http://127.0.0.1:3000", "http://[::1]:3000"})
    void httpsAndLoopbackHttpAreAllowed(String url) {
        assertTrue(CentralUrlPolicy.problem(url).isEmpty(), url);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "http://central.example.com", "ftp://central.example.com", "server.com", "https://"})
    void everythingElseIsRefused(String url) {
        assertTrue(CentralUrlPolicy.problem(url).isPresent(), url);
    }
}
