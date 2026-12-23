package io.github.mcengine.mclibs.common.central.config;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigOrEnvTest {

    private final Function<String, String> env = Map.of("MCCENTRAL_SERVER_URL", " https://env.example.com ")::get;

    @Test
    void configValueWins() {
        assertEquals("https://config.example.com", ConfigOrEnv.pick(" https://config.example.com ", "MCCENTRAL_SERVER_URL", env));
    }

    @Test
    void blankConfigFallsBackToTheEnvironment() {
        assertEquals("https://env.example.com", ConfigOrEnv.pick("  ", "MCCENTRAL_SERVER_URL", env));
        assertEquals("https://env.example.com", ConfigOrEnv.pick(null, "MCCENTRAL_SERVER_URL", env));
    }

    @Test
    void missingEverywhereIsBlank() {
        assertEquals("", ConfigOrEnv.pick("", "MCCENTRAL_SERVER_API_KEY", env));
    }
}
