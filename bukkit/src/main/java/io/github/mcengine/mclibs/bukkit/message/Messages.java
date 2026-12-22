package io.github.mcengine.mclibs.bukkit.message;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

/**
 * Sends a plugin's chat messages, each behind the plugin's name.
 *
 * @param prefix The text before every message, such as {@code [MCRealm] }, with its colors.
 */
public record Messages(String prefix) {

    /**
     * Creates the messages of a plugin.
     *
     * @param color The color of the name.
     * @param name  The name shown in brackets.
     * @return The messages.
     */
    public static Messages of(ChatColor color, String name) {
        return new Messages(color + "[" + name + "] " + ChatColor.RESET);
    }

    /**
     * Sends information.
     *
     * @param sender  Who reads it.
     * @param message The text.
     */
    public void info(CommandSender sender, String message) {
        sender.sendMessage(this.prefix + ChatColor.GRAY + message);
    }

    /**
     * Says that something worked.
     *
     * @param sender  Who reads it.
     * @param message The text.
     */
    public void success(CommandSender sender, String message) {
        sender.sendMessage(this.prefix + ChatColor.GREEN + message);
    }

    /**
     * Says that something failed.
     *
     * @param sender  Who reads it.
     * @param message The text.
     */
    public void error(CommandSender sender, String message) {
        sender.sendMessage(this.prefix + ChatColor.RED + message);
    }

    /**
     * Strips colors from a value a player or an item chose, so it cannot imitate
     * the plugin's own messages.
     *
     * @param value The value; may be null.
     * @return The plain text, {@code unknown} when it is missing.
     */
    public static String plain(String value) {
        return value == null || value.isEmpty() ? "unknown"
                : ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', value));
    }
}
