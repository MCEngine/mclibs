package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.log.RecordedTool;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Finds the running {@link AgentService} and hands it a plugin's tools.
 */
public final class AgentServices {

    /** The names of the tools each plugin registered. */
    private static final Map<String, Set<String>> TOOL_NAMES = new ConcurrentHashMap<>();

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
        PluginLog log = PluginLogs.of(plugin);
        tools.forEach(tool -> service.get().registerTool(new RecordedTool(tool, log)));
        Set<String> names = TOOL_NAMES.computeIfAbsent(plugin.getName(), name -> ConcurrentHashMap.newKeySet());
        tools.forEach(tool -> names.add(tool.getName()));
        plugin.getLogger().info("Registered " + tools.size() + " AI tools with MCAgents: "
                + tools.stream().map(AgentTool::getName).collect(Collectors.joining(", ")));
        return true;
    }

    /**
     * Gets the names of the tools a plugin registered, for an AI that works on that plugin alone.
     *
     * @param plugin The plugin name.
     * @return The names; empty when the plugin registered none.
     */
    public static List<String> toolNames(String plugin) {
        return List.copyOf(TOOL_NAMES.getOrDefault(plugin, Set.of()));
    }
}
