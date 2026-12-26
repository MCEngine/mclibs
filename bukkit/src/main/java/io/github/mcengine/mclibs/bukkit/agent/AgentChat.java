package io.github.mcengine.mclibs.bukkit.agent;

import org.bukkit.command.CommandSender;

/**
 * Lets a person talk to the AI from a command. MCAgentsChat implements it and registers it with
 * Bukkit's services manager. It keeps the conversations and holds each player to one message at a
 * time, over every plugin together.
 *
 * <p>The answer is shown to the sender. The AI gets only the tools of the named plugin that the
 * sender may use, so no tokens go to others.</p>
 */
public interface AgentChat {

    /**
     * Sends one prompt that nothing is remembered of.
     *
     * @param sender The player or the console that asks.
     * @param plugin The name of the plugin whose tools the AI gets.
     * @param text   The prompt, not blank.
     */
    void ask(CommandSender sender, String plugin, String text);

    /**
     * Opens a chat that remembers what was said, or goes on with it. Until the sender types
     * {@code exit}, their chat lines go to the AI.
     *
     * @param sender The player or the console that talks.
     * @param plugin The name of the plugin whose tools the AI gets.
     * @param text   The first message; blank to only open the chat.
     */
    void chat(CommandSender sender, String plugin, String text);
}
