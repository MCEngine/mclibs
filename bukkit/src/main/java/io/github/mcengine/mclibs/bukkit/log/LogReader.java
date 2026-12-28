package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** Answers {@code /{command} log}. MCLibs reads the log of every plugin, any other plugin only its own. */
final class LogReader {

    private static final String EVENTS = "events";
    private static final String AUDIT = "audit";
    private static final String STATUS = "status";
    private static final String EVERY_PLUGIN = "MCLibs";

    private final Plugin plugin;
    private final String permission;
    private final boolean readsAll;

    LogReader(Plugin plugin, String permission) {
        this.plugin = plugin;
        this.permission = permission;
        this.readsAll = plugin.getName().equals(EVERY_PLUGIN);
    }

    boolean reads(String action) {
        return actions().contains(action.toLowerCase(Locale.ROOT));
    }

    private List<String> actions() {
        return this.readsAll ? List.of(EVENTS, AUDIT, STATUS) : List.of(EVENTS, AUDIT);
    }

    boolean allows(CommandSender sender) {
        return sender.hasPermission(this.permission);
    }

    /**
     * Names the subcommand to whoever may use it.
     *
     * @return Whether the sender may.
     */
    boolean help(CommandSender sender, String label) {
        if (!allows(sender)) {
            return false;
        }
        sender.sendMessage(ChatColor.GRAY + "  /" + label + " log events [filters] [page]" + ChatColor.DARK_GRAY + " - what happened");
        sender.sendMessage(ChatColor.GRAY + "  /" + label + " log audit [filters] [page]" + ChatColor.DARK_GRAY + " - who changed what");
        sender.sendMessage(ChatColor.DARK_GRAY + "    filters: player:<name> type:<type> severity:<severity> since:<30m|12h|7d> server:<id>"
                + (this.readsAll ? " plugin:<name>" : ""));
        if (this.readsAll) {
            sender.sendMessage(ChatColor.GRAY + "  /" + label + " log status" + ChatColor.DARK_GRAY + " - whether the log is stored");
        }
        return true;
    }

    void answer(CommandSender sender, String label, String[] args) {
        if (!allows(sender)) {
            sender.sendMessage(ChatColor.RED + "You need the permission " + this.permission + ".");
            return;
        }
        LogHome home = LogHome.current();
        if (home == null) {
            sender.sendMessage(ChatColor.RED + "The log is turned off in the config.yml of MCLibs.");
        } else if (args[1].equalsIgnoreCase(STATUS)) {
            LogView.health(home.health(), home.serverId().toString()).forEach(line -> sender.sendMessage(ChatColor.GRAY + line));
        } else {
            boolean audit = args[1].equalsIgnoreCase(AUDIT);
            lines(audit, List.of(args).subList(2, args.length)).exceptionally(error -> List.of(ChatColor.RED + ErrorText.of(error)))
                    .thenAccept(lines -> lines.forEach(sender::sendMessage));
        }
    }

    private CompletableFuture<List<String>> lines(boolean audit, List<String> words) {
        // Finding a player by name may read the disk.
        return CompletableFuture.supplyAsync(() -> filter(audit, words)).thenCompose(filter ->
                PluginLogs.entries(filter.query()).thenApply(entries -> page(entries, filter.page())));
    }

    LogFilter filter(boolean audit, List<String> words) {
        return LogFilter.parse(words, audit, this.readsAll ? null : this.plugin.getName(), this::player, System.currentTimeMillis());
    }

    @SuppressWarnings("deprecation")
    private UUID player(String name) {
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException e) {
            return this.plugin.getServer().getOfflinePlayer(name).getUniqueId();
        }
    }

    private List<String> page(List<LogEntry> entries, int page) {
        List<LogEntry> shown = entries.stream().skip((page - 1L) * LogFilter.ROWS).toList();
        String title = ChatColor.GOLD + "Log, page " + page + (shown.isEmpty() ? ": nothing" : shown.size() == LogFilter.ROWS
                ? ", more on page " + (page + 1) : "");
        return Stream.concat(Stream.of(title), shown.stream().map(entry -> LogView.color(entry) + LogView.line(entry, this.readsAll))).toList();
    }

    /** {@return the words that fit after {@code log}} */
    List<String> words(String[] args) {
        if (args.length == 2) {
            return actions();
        }
        if (args[1].equalsIgnoreCase(STATUS)) {
            return List.of();
        }
        List<String> words = new ArrayList<>(LogFilter.NAMES);
        Stream.of("1h", "24h", "7d", "30d").map("since:"::concat).forEach(words::add);
        Arrays.stream(LogSeverity.values()).map(severity -> "severity:" + severity.code()).forEach(words::add);
        LogHome home = LogHome.current();
        if (home != null) {
            home.queue().types(this.readsAll ? null : this.plugin.getName()).forEach(type -> words.add("type:" + type));
        }
        this.plugin.getServer().getOnlinePlayers().forEach(player -> words.add("player:" + player.getName()));
        if (this.readsAll) {
            words.add(LogFilter.PLUGIN);
        }
        return words;
    }
}
