package io.github.mcengine.mclibs.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.PluginIntroduction;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PluginIntroductionTest {

    @Test
    void namesThePluginAndOnlyTheCommandsTheReaderMayUse() {
        Plugin plugin = mock(Plugin.class);
        PluginDescriptionFile description = mock(PluginDescriptionFile.class);
        Permissible reader = mock(Permissible.class);
        when(plugin.getDescription()).thenReturn(description);
        when(description.getName()).thenReturn("MCSample");
        when(description.getDescription()).thenReturn("Keeps samples.");
        when(description.getPermissions()).thenReturn(List.of(
                new Permission("a.command.list", "List with /sample list"),
                new Permission("a.command.delete", "Delete with /sample delete")));
        when(reader.hasPermission("a.command.list")).thenReturn(true);

        String text = PluginIntroduction.of(plugin, reader);

        assertTrue(text.contains("MCSample. Keeps samples."));
        assertTrue(text.contains("/sample list"));
        assertFalse(text.contains("/sample delete"));
    }
}
