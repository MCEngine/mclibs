package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * One group of subcommands of {@code /mclibs}, such as {@code token}. Every other word goes to the executor before it.
 *
 * @param group      The first word.
 * @param permission The node all of them need.
 * @param usage      How each of them is typed, without the command.
 * @param action     Does the work.
 * @param words      What can be typed as the last word.
 * @param executor   The executor of the other words.
 * @param completer  Its tab completer.
 */
record CommandGroup(String group, String permission, List<String> usage, Action action,
                    Function<String[], Collection<String>> words, CommandExecutor executor, TabCompleter completer) implements TabExecutor {

    /** Does the work of a group. */
    @FunctionalInterface
    interface Action {

        /** {@return what to tell the sender, null when the words are wrong} */
        CompletableFuture<String> run(CommandSender sender, String[] args);
    }

    /** Puts a group before what the command does now. */
    static void enable(JavaPlugin mclibs, String command, String group, String permission, List<String> usage,
                       Action action, Function<String[], Collection<String>> words) {
        PluginCommand target = mclibs.getCommand(command);
        if (target != null) {
            CommandGroup own = new CommandGroup(group, permission, usage, action, words, target.getExecutor(),
                    target.getTabCompleter());
            target.setExecutor(own);
            target.setTabCompleter(own);
        }
    }

    /** {@return who a secret is asked from} */
    static ToolCaller caller(CommandSender sender) {
        return sender instanceof Player player ? ToolCaller.player(player.getUniqueId()) : ToolCaller.SERVER;
    }

    /** Shows how subcommands are typed, only to whoever may use them. */
    static void showUsage(CommandSender sender, String permission, String label, List<String> usage) {
        if (sender.hasPermission(permission)) {
            usage.forEach(line -> sender.sendMessage(ChatColor.GRAY + "  /" + label + " " + line));
        }
    }

    /** {@return whether the input asks for the help of the command} */
    static boolean isHelp(String[] args) {
        return args.length == 1 && args[0].equalsIgnoreCase("help");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || !this.group.equalsIgnoreCase(args[0])) {
            boolean known = this.executor.onCommand(sender, command, label, args);
            if (isHelp(args)) {
                showUsage(sender, this.permission, label, this.usage);
            }
            return known;
        }
        if (!sender.hasPermission(this.permission)) {
            sender.sendMessage(ChatColor.RED + "You need the permission " + this.permission + ".");
            return true;
        }
        CompletableFuture<String> answer = this.action.run(sender, args);
        if (answer == null) {
            showUsage(sender, this.permission, label, this.usage);
            return true;
        }
        answer.exceptionally(error -> ChatColor.RED + ErrorText.of(error))
                .thenAccept(text -> text.lines().forEach(sender::sendMessage));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args.length > 1 && this.group.equalsIgnoreCase(args[0])) {
            return sender.hasPermission(this.permission) ? this.words.apply(args).stream()
                    .filter(word -> word.toLowerCase(Locale.ROOT).startsWith(typed)).sorted().toList() : List.of();
        }
        List<String> others = this.completer == null ? null : this.completer.onTabComplete(sender, command, alias, args);
        List<String> all = new ArrayList<>(others == null ? List.of() : others);
        if (args.length == 1 && this.group.startsWith(typed) && sender.hasPermission(this.permission)) {
            all.add(this.group);
        }
        return all;
    }
}
