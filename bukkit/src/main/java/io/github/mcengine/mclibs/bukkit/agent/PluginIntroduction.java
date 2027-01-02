package io.github.mcengine.mclibs.bukkit.agent;

import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;

import java.util.List;

/**
 * Tells an AI which plugin a conversation is about, from the plugin's own {@code plugin.yml}: its description and
 * what the person may do with its commands. A plugin writes its introduction there.
 */
public final class PluginIntroduction {

    private static final String COMMAND_NODE = ".command.";

    private PluginIntroduction() {
    }

    /**
     * Writes the introduction.
     *
     * @param plugin The plugin talked about.
     * @param reader Who asks; only commands they may use are named.
     * @return The text to put in front of their prompt.
     */
    public static String of(Plugin plugin, Permissible reader) {
        PluginDescriptionFile description = plugin.getDescription();
        StringBuilder text = new StringBuilder("You are helping with the Minecraft plugin ").append(description.getName())
                .append(". ").append(description.getDescription() == null ? "" : description.getDescription())
                .append("\nAnswer about this plugin only. Name no command of another plugin and invent none.");
        List<String> commands = description.getPermissions().stream()
                .filter(permission -> permission.getName().contains(COMMAND_NODE) && reader.hasPermission(permission.getName()))
                .map(Permission::getDescription).filter(line -> !line.isBlank()).toList();
        if (!commands.isEmpty()) {
            text.append("\nWhat this person may do:");
            commands.forEach(line -> text.append("\n- ").append(line));
        }
        return text.toString();
    }
}
