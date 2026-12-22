package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Finds the running {@link AgentService} and hands it a plugin's tools.
 */
public final class AgentServices {

    private AgentServices() {
    }

    /**
     * Finds the agent service. Look it up on each use: it is gone while
     * MCAgents is missing, switched off or reloading.
     *
     * @param plugin The plugin that asks.
     * @return The service, empty when none is running.
     */
    public static Optional<AgentService> find(Plugin plugin) {
        return Optional.ofNullable(plugin.getServer().getServicesManager().load(AgentService.class));
    }

    /**
     * Registers a plugin's tools, and logs what happened. Without an agent
     * service it does nothing else, so the plugin carries on.
     *
     * @param plugin The plugin.
     * @param tools  Its tools.
     * @return True when an agent service took them.
     */
    public static boolean register(Plugin plugin, List<? extends AgentTool> tools) {
        Optional<AgentService> service = find(plugin);
        if (service.isEmpty()) {
            plugin.getLogger().info("MCAgents is not running; no AI tools were registered.");
            return false;
        }
        tools.forEach(service.get()::registerTool);
        plugin.getLogger().info("Registered " + tools.size() + " AI tools with MCAgents: "
                + tools.stream().map(AgentTool::getName).collect(Collectors.joining(", ")));
        return true;
    }
}
