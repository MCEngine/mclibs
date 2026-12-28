package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.LogOrigin;
import io.github.mcengine.mclibs.common.log.LoggerEntries;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.Server;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Handler;

/**
 * The log of every plugin: an event log of what happens, and an audit log of who changed what. The entries of all plugins
 * are in the database of MCLibs, and an owner reads them with {@code /{command} log}.
 */
public final class PluginLogs {

    private static final Map<String, PluginLog> LOGS = new ConcurrentHashMap<>();
    private static final Map<String, Handler> HANDLERS = new ConcurrentHashMap<>();

    private PluginLogs() {
    }

    /**
     * Gives a plugin its log. It works from {@code onEnable} on, also when the log is turned off: then nothing is kept.
     *
     * @param plugin The plugin.
     * @return Its log.
     */
    public static PluginLog of(Plugin plugin) {
        return LOGS.computeIfAbsent(plugin.getName(), name -> create(plugin));
    }

    private static PluginLog create(Plugin plugin) {
        LogHome home = LogHome.current();
        if (home == null) {
            return PluginLog.to(entry -> { });
        }
        LogOrigin origin = new LogOrigin(plugin.getName(), plugin.getDescription().getVersion(), home.serverId(), home.instanceId());
        return new PluginLog(origin, System::currentTimeMillis, entry -> home.queue().add(named(plugin.getServer(), entry)));
    }

    /** Adds the names of the players who are online, so a person can read the entry without looking them up. */
    private static LogEntry named(Server server, LogEntry entry) {
        LogActor actor = entry.actor();
        String actorName = actor.name() == null ? name(server, actor.id()) : actor.name();
        String playerName = entry.attributes().containsKey("player") || entry.attributes().size() >= LogEntry.MAX_ATTRIBUTES ? null
                : name(server, entry.playerId());
        if (actorName == null && playerName == null) {
            return entry;
        }
        Map<String, String> attributes = new LinkedHashMap<>();
        if (playerName != null) {
            attributes.put("player", playerName);
        }
        attributes.putAll(entry.attributes());
        return new LogEntry(entry.id(), entry.plugin(), entry.pluginVersion(), entry.type(), entry.category(), entry.severity(),
                entry.source(), entry.occurredAt(), entry.serverId(), entry.instanceId(), entry.playerId(),
                new LogActor(actor.type(), actor.id(), actorName), entry.correlationId(), attributes);
    }

    private static String name(Server server, UUID id) {
        Player player = id == null ? null : server.getPlayer(id);
        return player == null ? null : player.getName();
    }

    /**
     * Gives a command {@code log events} and {@code log audit}, and starts to record on its own: the start and the stop of
     * the plugin, who uses its commands, and the warnings and errors it writes to the console. Call it last, after everything
     * else that adds subcommands.
     *
     * @param plugin     The plugin.
     * @param command    The command of {@code plugin.yml} that gets {@code log}.
     * @param permission What the node starts with; the node is this and {@code .log}.
     */
    public static void enable(JavaPlugin plugin, String command, String permission) {
        PluginLog log = of(plugin);
        record(plugin.getCommand(command), log, new LogReader(plugin, permission + ".log"));
        plugin.getDescription().getCommands().keySet().stream().filter(name -> !name.equals(command))
                .forEach(name -> record(plugin.getCommand(name), log, null));
        Handler handler = new LoggerEntries(log);
        plugin.getLogger().addHandler(handler);
        HANDLERS.put(plugin.getName(), handler);
        log.record(LogDraft.operation("plugin.started").source("server").with("database", plugin.getConfig().getString("database.type")));
    }

    private static void record(PluginCommand command, PluginLog log, LogReader reader) {
        if (command != null) {
            LogCommand recorded = new LogCommand(command.getExecutor(), command.getTabCompleter(), log, reader);
            command.setExecutor(recorded);
            command.setTabCompleter(recorded);
        }
    }

    /** {@return the log of a plugin that has one already} */
    static Optional<PluginLog> find(String plugin) {
        return Optional.ofNullable(LOGS.get(plugin));
    }

    /** Ends the log of a plugin that stops. */
    static void disabled(Plugin plugin) {
        PluginLog log = LOGS.remove(plugin.getName());
        Handler handler = HANDLERS.remove(plugin.getName());
        if (handler != null) {
            plugin.getLogger().removeHandler(handler);
        }
        if (log != null) {
            log.record(LogDraft.operation("plugin.stopped").source("server"));
        }
    }

    static void forget() {
        LOGS.clear();
    }

    static Collection<PluginLog> all() {
        return LOGS.values();
    }

    /**
     * Reads the log. Only show it to a person who may read the log of the plugin.
     *
     * @param query Which entries.
     * @return The entries, the newest first. It fails with {@link IllegalStateException} when the log is turned off.
     */
    public static CompletableFuture<List<LogEntry>> entries(LogQuery query) {
        LogHome home = LogHome.current();
        return home == null ? CompletableFuture.failedFuture(new IllegalStateException("The log is turned off in the config.yml of MCLibs."))
                : CompletableFuture.supplyAsync(() -> home.store().find(query));
    }
}
