package io.github.mcengine.mclibs.bukkit;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks what the server reads about the command before any code runs. */
class PluginDescriptorTest {

    private final YamlConfiguration plugin = new YamlConfiguration();

    PluginDescriptorTest() {
        // A permission node contains dots, the default path separator.
        this.plugin.options().pathSeparator('/');
        assertDoesNotThrow(() -> this.plugin.load(new File("src/main/resources/plugin.yml")));
    }

    @Test
    void theServerHidesTheCommandFromAPlayerWithoutAnyOfItsNodes() {
        assertEquals(this.plugin.getConfigurationSection("permissions").getKeys(false),
                Set.of(this.plugin.getString("commands/mclibs/permission").split(";")));
    }

    @Test
    void theUsageThatEveryoneMaySeeNamesNoSubcommand() {
        assertEquals("/mclibs help", this.plugin.getString("commands/mclibs/usage"));
    }
}
