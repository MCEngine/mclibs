package io.github.mcengine.mclibs.bukkit.version;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Answers {@code version check} and hands every other input to the plugin's own command.
 *
 * @param executor   The plugin's executor.
 * @param completer  The plugin's completer; null when it has none.
 * @param permission The node {@code version check} needs.
 * @param check      Runs the check for a sender.
 */
record VersionCommand(CommandExecutor executor, TabCompleter completer, String permission,
                      Consumer<CommandSender> check) implements TabExecutor {

    private static final String GROUP = "version";
    private static final String ACTION = "check";

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Only the whole subcommand is taken, so a market or a world may still be named "version".
        if (args.length != 2 || !GROUP.equalsIgnoreCase(args[0]) || !ACTION.equalsIgnoreCase(args[1])) {
            boolean known = this.executor.onCommand(sender, command, label, args);
            return known || help(sender, label, args);
        }
        if (sender.hasPermission(this.permission)) {
            this.check.accept(sender);
        } else {
            sender.sendMessage(ChatColor.RED + "You need the permission " + this.permission + ".");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> own = this.completer == null ? null : this.completer.onTabComplete(sender, command, alias, args);
        String offered = offer(args);
        if (offered == null || !sender.hasPermission(this.permission)) {
            return own;
        }
        List<String> all = new ArrayList<>(own == null ? List.of() : own);
        all.add(offered);
        return all;
    }

    /**
     * Answers {@code help} for a plugin without a help of its own, and names the subcommand only to whoever may use it.
     *
     * @return Whether the input was {@code help}.
     */
    private boolean help(CommandSender sender, String label, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("help")) {
            return false;
        }
        if (sender.hasPermission(this.permission)) {
            sender.sendMessage(ChatColor.GRAY + "  /" + label + " version check" + ChatColor.DARK_GRAY + " - look for a newer version");
        }
        return true;
    }

    /** {@return the word of {@code version check} that fits what is typed, null when none does} */
    private static String offer(String[] args) {
        String word = switch (args.length) {
            case 1 -> GROUP;
            case 2 -> GROUP.equalsIgnoreCase(args[0]) ? ACTION : null;
            default -> null;
        };
        return word != null && word.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT)) ? word : null;
    }
}
