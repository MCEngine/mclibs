package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Runs {@code /mclibs settings}, with which a person reads and changes the settings of every plugin. */
public final class SettingsCommand implements TabExecutor {

    /** The node it needs. */
    static final String PERMISSION = "mcengine.mclibs.command.settings";

    private static final String GROUP = "settings";
    private static final String GET = "get";
    private static final String SET = "set";
    private static final String RESET = "reset";
    private static final String REMOVE = "remove";
    private static final String SECRET = "secret";
    private static final List<String> ACTIONS = List.of(GET, SET, SECRET, RESET, REMOVE);

    private static final List<String> USAGE = List.of("settings get <plugin> [setting]",
            "settings set <plugin> <setting> <value>", "settings secret <plugin> <setting>",
            "settings reset <plugin> <setting>", "settings remove <plugin> <entry>");

    SettingsCommand() {
    }

    /**
     * Gives a command the subcommand.
     *
     * @param mclibs  MCLibs.
     * @param command The command of {@code plugin.yml}.
     */
    public static void enable(JavaPlugin mclibs, String command) {
        PluginCommand target = mclibs.getCommand(command);
        if (target != null) {
            SettingsCommand settings = new SettingsCommand();
            target.setExecutor(settings);
            target.setTabCompleter(settings);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || !GROUP.equalsIgnoreCase(args[0])) {
            if (CommandGroup.isHelp(args)) {
                CommandGroup.showUsage(sender, PERMISSION, label, USAGE);
            }
            return false;
        }
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(ChatColor.RED + "You need the permission " + PERMISSION + ".");
            return true;
        }
        if (args.length < 3) {
            CommandGroup.showUsage(sender, PERMISSION, label, USAGE);
            return true;
        }
        Optional<String> plugin = PluginSettings.plugins().stream().filter(args[2]::equalsIgnoreCase).findFirst();
        if (plugin.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "There is no plugin '" + args[2] + "' with settings.");
            return true;
        }
        CompletableFuture<String> answer = run(sender, plugin.get(), args);
        if (answer == null) {
            CommandGroup.showUsage(sender, PERMISSION, label, USAGE);
            return true;
        }
        answer.exceptionally(error -> ChatColor.RED + ErrorText.of(error))
                .thenAccept(text -> text.lines().forEach(sender::sendMessage));
        return true;
    }

    /** {@return what to tell the sender, null when the words are wrong} */
    private static CompletableFuture<String> run(CommandSender sender, String plugin, String[] args) {
        PluginSettings settings = PluginSettings.of(plugin).orElseThrow();
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals(GET) && args.length <= 4) {
            return LogContext.async(() -> SettingsView.show(settings, args.length == 4 ? args[3] : ""));
        }
        if (action.equals(SET) && args.length > 4) {
            String value = String.join(" ", Arrays.copyOfRange(args, 4, args.length));
            return LogContext.async(() -> SettingEdits.change(settings, args[3], value));
        }
        if (args.length != 4) {
            return null;
        }
        return switch (action) {
            case RESET -> LogContext.async(() -> SettingEdits.change(settings, args[3], null));
            case REMOVE -> LogContext.async(() -> SettingEdits.remove(settings, args[3]));
            case SECRET -> SettingEdits.ask(plugin, settings, args[3], CommandGroup.caller(sender));
            default -> null;
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION) || args.length > 1 && !GROUP.equalsIgnoreCase(args[0])) {
            return List.of();
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return words(args).stream().filter(word -> word.toLowerCase(Locale.ROOT).startsWith(typed)).sorted().toList();
    }

    private static Collection<String> words(String[] args) {
        return switch (args.length) {
            case 1 -> List.of(GROUP);
            case 2 -> ACTIONS;
            case 3 -> PluginSettings.plugins();
            case 4 -> PluginSettings.of(args[2]).map(settings -> settings.paths().stream()
                    .filter(path -> !SECRET.equalsIgnoreCase(args[1]) || SettingValues.isSecret(path)).toList()).orElse(List.of());
            case 5 -> SET.equalsIgnoreCase(args[1]) && PluginSettings.of(args[2])
                    .map(settings -> settings.defaults().isBoolean(args[3])).orElse(false) ? List.of("true", "false") : List.of();
            default -> List.of();
        };
    }
}
