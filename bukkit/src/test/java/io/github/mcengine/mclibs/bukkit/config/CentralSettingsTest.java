package io.github.mcengine.mclibs.bukkit.config;

import io.github.mcengine.mclibs.common.central.config.CentralEndpoint;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CentralSettingsTest {

    private final Function<String, String> env = Map.of(
            "MCCENTRAL_SERVER_URL", "https://env.example.com",
            "MCCENTRAL_SERVER_API_KEY", "env-key")::get;

    @Test
    void configValuesWin() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("central.MCCENTRAL_SERVER_URL", "https://config.example.com/");
        config.set("central.MCCENTRAL_SERVER_API_KEY", "config-key");
        config.set("central.timeout_seconds", 4);
        assertEquals(new CentralEndpoint("https://config.example.com", "config-key", 4),
                CentralSettings.read(config.getConfigurationSection("central"), env));
    }

    @Test
    void blankValuesComeFromTheEnvironment() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("central.MCCENTRAL_SERVER_URL", "");
        config.set("central.MCCENTRAL_SERVER_API_KEY", "");
        assertEquals(new CentralEndpoint("https://env.example.com", "env-key", 10),
                CentralSettings.read(config.getConfigurationSection("central"), env));
    }

    @Test
    void aMissingBlockUsesTheEnvironmentAndTheDefaultTimeout() {
        assertEquals(new CentralEndpoint("https://env.example.com", "env-key", 10), CentralSettings.read(null, env));
    }
}
