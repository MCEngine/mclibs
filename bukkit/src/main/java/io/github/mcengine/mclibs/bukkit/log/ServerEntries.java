package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.bukkit.server.ServerType;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Records in the log of MCLibs what belongs to no plugin: the start of the server and the visits of players. */
final class ServerEntries implements Listener {

    private final Plugin mclibs;
    private final PlayerContexts contexts = new PlayerContexts();
    private final Map<UUID, Long> joined = new ConcurrentHashMap<>();

    private ServerEntries(Plugin mclibs) {
        this.mclibs = mclibs;
    }

    static void register(Plugin mclibs) {
        mclibs.getServer().getPluginManager().registerEvents(new ServerEntries(mclibs), mclibs);
    }

    @EventHandler
    void onLoad(ServerLoadEvent event) {
        if (event.getType() == ServerLoadEvent.LoadType.STARTUP) {
            this.contexts.register(this.mclibs);
        }
        PluginLogs.of(this.mclibs).record(LogDraft.operation(event.getType() == ServerLoadEvent.LoadType.STARTUP ? "server.started" : "server.reloaded")
                .source("server").with("software", ServerType.current()).with("minecraft", this.mclibs.getServer().getBukkitVersion())
                .with("java", System.getProperty("java.version"))
                .with("plugins", Arrays.stream(this.mclibs.getServer().getPluginManager().getPlugins()).filter(Plugin::isEnabled).count()));
    }

    @EventHandler
    void onDisable(PluginDisableEvent event) {
        PluginLogs.disabled(event.getPlugin());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onJoin(PlayerJoinEvent event) {
        this.joined.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
        record(event.getPlayer(), LogDraft.activity("player.joined").with("first_time", !event.getPlayer().hasPlayedBefore()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onKick(PlayerKickEvent event) {
        record(event.getPlayer(), LogDraft.activity("player.kicked"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        Long since = this.joined.remove(event.getPlayer().getUniqueId());
        record(event.getPlayer(), LogDraft.activity("player.left")
                .with("seconds", since == null ? null : (System.currentTimeMillis() - since) / 1000));
    }

    /** Menus belong to the plugin that made their holder. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onOpen(InventoryOpenEvent event) {
        // A chest in the world has a place, and asking it for its holder copies the block.
        InventoryHolder holder = event.getInventory().getLocation() == null ? event.getInventory().getHolder() : null;
        if (holder == null) {
            return;
        }
        owner(holder.getClass()).flatMap(PluginLogs::find).ifPresent(log ->
                LogContext.start(LogActor.player(event.getPlayer().getUniqueId(), event.getPlayer().getName())).run(() ->
                        log.record(LogDraft.activity("menu.opened").source("menu").with("menu", holder.getClass().getSimpleName()))));
    }

    private static Optional<String> owner(Class<?> type) {
        try {
            return Optional.of(JavaPlugin.getProvidingPlugin(type).getName());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Optional.empty();
        }
    }

    private void record(Player player, LogDraft draft) {
        LogContext.start(LogActor.player(player.getUniqueId(), player.getName()))
                .run(() -> PluginLogs.of(this.mclibs).record(draft.source("server").player(player.getUniqueId())));
    }
}
