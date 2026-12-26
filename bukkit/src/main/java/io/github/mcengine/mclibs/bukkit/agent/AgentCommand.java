package io.github.mcengine.mclibs.bukkit.agent;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Hands {@code ask} and {@code chat} to the AI chat and every other input to the plugin's own command.
 *
 * @param executor   The plugin's executor.
 * @param completer  The plugin's completer; null when it has none.
 * @param plugin     The plugin whose tools the AI gets.
 * @param permission What the nodes of both subcommands start with.
 * @param chat       Finds the running AI chat.
 */
record AgentCommand(CommandExecutor executor, TabCompleter completer, String plugin, String permission,
                    Supplier<Optional<AgentChat>> chat) implements TabExecutor {

    private static final String ASK = "ask";
    private static final String CHAT = "chat";

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (!isOurs(action)) {
            boolean known = this.executor.onCommand(sender, command, label, args);
            if (action.equals("help")) {
                help(sender, label);
            }
            return known;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        Optional<AgentChat> running = this.chat.get();
        if (!sender.hasPermission(node(action))) {
            sender.sendMessage(ChatColor.RED + "You need the permission " + node(action) + ".");
        } else if (running.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "The AI is not available: this server does not run MCAgentsChat.");
        } else if (action.equals(CHAT)) {
            running.get().chat(sender, this.plugin, text);
        } else if (text.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Usage: /" + label + " " + ASK + " <text>");
        } else {
            running.get().ask(sender, this.plugin, text);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length > 1 && isOurs(args[0].toLowerCase(Locale.ROOT))) {
            return List.of();
        }
        List<String> own = this.completer == null ? null : this.completer.onTabComplete(sender, command, alias, args);
        if (args.length != 1 || this.chat.get().isEmpty()) {
            return own;
        }
        List<String> all = new ArrayList<>(own == null ? List.of() : own);
        for (String word : List.of(ASK, CHAT)) {
            if (word.startsWith(args[0].toLowerCase(Locale.ROOT)) && sender.hasPermission(node(word))) {
                all.add(word);
            }
        }
        return all;
    }

    /** Adds both subcommands below the help of the plugin, for whoever may use them. */
    private void help(CommandSender sender, String label) {
        if (this.chat.get().isEmpty()) {
            return;
        }
        if (sender.hasPermission(node(ASK))) {
            sender.sendMessage(ChatColor.GRAY + "  /" + label + " ask <text>" + ChatColor.DARK_GRAY + " - ask the AI one thing");
        }
        if (sender.hasPermission(node(CHAT))) {
            sender.sendMessage(ChatColor.GRAY + "  /" + label + " chat [text]" + ChatColor.DARK_GRAY + " - talk to the AI, type exit to end");
        }
    }

    private String node(String action) {
        return this.permission + "." + action;
    }

    private static boolean isOurs(String word) {
        return word.equals(ASK) || word.equals(CHAT);
    }
}
