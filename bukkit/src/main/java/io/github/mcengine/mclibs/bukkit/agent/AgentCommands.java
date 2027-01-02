package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.bukkit.log.LogTools;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.settings.LocalData;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.settings.SettingsTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gives a plugin {@code /{command} ask <text>} and {@code /{command} chat [text]}, where the AI gets
 * only the tools that plugin registered with {@link AgentServices#register}. The tools for its settings
 * and for its text files, which are in the database, are among them.
 */
public final class AgentCommands {

    private static final Map<String, String> CHAT_PERMISSIONS = new ConcurrentHashMap<>();

    private AgentCommands() {
    }

    /**
     * Adds both subcommands. Call it in {@code onEnable}, after the command has its executor and its
     * tab completer. They need the nodes {@code {permission}.ask} and {@code {permission}.chat}, and the
     * tools for the settings and the files need {@code {permission}.settings} and
     * {@code {permission}.files}. The plugin declares them in its {@code plugin.yml}; a node it leaves
     * out for the tools is for operators.
     *
     * @param plugin     The plugin.
     * @param command    The command of {@code plugin.yml} that gets the subcommands.
     * @param permission What the nodes start with, without a dot at the end.
     */
    public static void enable(JavaPlugin plugin, String command, String permission) {
        if (PluginSettings.of(plugin.getName()).isPresent()) {
            AgentServices.register(plugin, SettingsTools.of(plugin.getName(), permission + ".settings"));
        }
        AgentServices.register(plugin, FileTools.of(plugin.getName(), LocalData.files(plugin), permission + ".files",
                PluginLogs.of(plugin)));
        AgentServices.register(plugin, LogTools.of(plugin, permission + ".log"));
        CHAT_PERMISSIONS.put(plugin.getName(), permission + ".chat");
        PluginCommand target = plugin.getCommand(command);
        if (target != null) {
            AgentCommand subcommands = new AgentCommand(target.getExecutor(), target.getTabCompleter(),
                    plugin.getName(), permission,
                    () -> Optional.ofNullable(plugin.getServer().getServicesManager().load(AgentChat.class)));
            target.setExecutor(subcommands);
            target.setTabCompleter(subcommands);
        }
    }

    /**
     * Finds the node a player needs to go on with a chat about a plugin.
     *
     * @param plugin The plugin name.
     * @return The node, empty when the plugin has no chat on this server.
     */
    public static Optional<String> chatPermission(String plugin) {
        return Optional.ofNullable(CHAT_PERMISSIONS.get(plugin));
    }
}
