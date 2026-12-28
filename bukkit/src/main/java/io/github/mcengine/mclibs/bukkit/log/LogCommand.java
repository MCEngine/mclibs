package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Records each use of the command of a plugin, and answers {@code log}.
 *
 * @param executor  The plugin's executor.
 * @param completer The plugin's completer; null when it has none.
 * @param log       The log of the plugin.
 * @param reader    Shows the log.
 */
record LogCommand(CommandExecutor executor, TabCompleter completer, PluginLog log, LogReader reader) implements TabExecutor {

    private static final String GROUP = "log";
    /** Deeper words are values, and nobody needs them all. */
    private static final int MAX_WORDS = 5;
    private static final String HIDDEN = "?";

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        LogContext context = LogContext.start(Senders.actor(sender));
        LogDraft used = LogDraft.activity("command.used").source("command")
                .with("command", (command.getName() + ' ' + words(sender, command, label, args)).trim());
        long start = System.nanoTime();
        try {
            boolean known = context.call(() -> run(sender, command, label, args));
            used.with("result", known ? null : "usage");
            return known;
        } catch (RuntimeException e) {
            used.with("result", "failed").with("error", (e.getCause() == null ? e : e.getCause()).getClass().getSimpleName());
            throw e;
        } finally {
            context.run(() -> this.log.record(used.with("ms", (System.nanoTime() - start) / 1_000_000)));
        }
    }

    private boolean run(CommandSender sender, Command command, String label, String[] args) {
        // Only the whole subcommand is taken, so a market or a world may still be named "log".
        if (this.reader == null) {
            return this.executor.onCommand(sender, command, label, args);
        }
        if (args.length > 1 && GROUP.equalsIgnoreCase(args[0]) && this.reader.reads(args[1])) {
            this.reader.answer(sender, label, args);
            return true;
        }
        boolean known = this.executor.onCommand(sender, command, label, args);
        if (args.length == 1 && (args[0].equalsIgnoreCase("help") || !known && GROUP.equalsIgnoreCase(args[0]))) {
            return this.reader.help(sender, label) || known;
        }
        return known;
    }

    /**
     * Names what was typed. A word that the plugin would not offer may be a password or the text of a person, so it is hidden.
     */
    private String words(CommandSender sender, Command command, String label, String[] args) {
        List<String> words = new ArrayList<>();
        for (int i = 0; i < Math.min(args.length, MAX_WORDS); i++) {
            String word = args[i];
            words.add(offered(sender, command, label, Arrays.copyOf(args, i + 1)).stream().anyMatch(word::equalsIgnoreCase) ? word : HIDDEN);
        }
        return String.join(" ", words) + (args.length > MAX_WORDS ? " ..." : "");
    }

    private List<String> offered(CommandSender sender, Command command, String label, String[] args) {
        try {
            List<String> offered = onTabComplete(sender, command, label, args);
            return offered == null ? List.of() : offered;
        } catch (RuntimeException e) {
            // The command must work also when its completer does not.
            return List.of();
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> own = this.completer == null ? null : this.completer.onTabComplete(sender, command, alias, args);
        if (this.reader == null) {
            return own;
        }
        List<String> ours = args.length == 1 ? List.of(GROUP) : GROUP.equalsIgnoreCase(args[0]) ? this.reader.words(args) : List.of();
        if (ours.isEmpty() || !this.reader.allows(sender)) {
            return own;
        }
        List<String> all = new ArrayList<>(own == null ? List.of() : own);
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        ours.stream().filter(word -> word.toLowerCase(Locale.ROOT).startsWith(typed)).forEach(all::add);
        return all;
    }
}
