package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentServicesTest {

    private final Plugin plugin = mock(Plugin.class);
    private final ServicesManager services = mock(ServicesManager.class);
    private final AgentTool tool = mock(AgentTool.class);

    @BeforeEach
    void setUp() {
        Server server = mock(Server.class);
        when(this.plugin.getServer()).thenReturn(server);
        when(this.plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(server.getServicesManager()).thenReturn(this.services);
        when(this.tool.getName()).thenReturn("example");
    }

    @Test
    void withoutAServiceNothingIsRegistered() {
        when(this.plugin.getName()).thenReturn("Off");
        assertFalse(AgentServices.register(this.plugin, List.of(this.tool)));
    }

    @Test
    void everyToolReachesTheService() {
        AgentService service = mock(AgentService.class);
        when(this.services.load(AgentService.class)).thenReturn(service);
        when(this.plugin.getName()).thenReturn("Shop");

        assertTrue(AgentServices.register(this.plugin, List.of(this.tool)));
        verify(service).registerTool(argThat(registered -> registered.getName().equals("example")));
        assertEquals(List.of("example"), AgentServices.toolNames("Shop"));
        assertEquals(List.of(), AgentServices.toolNames("Other"));
    }

    @Test
    void readsTheAgentsBlock() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("agents.token", "key");
        config.set("agents.text", "Vendor/Model");

        AgentsSettings settings = AgentsConfig.read(config);
        assertEquals("key", settings.token());
        assertEquals("vendor/model", settings.model(Modality.TEXT));
        assertTrue(settings.globalModel(Modality.AUDIO));
    }
}
