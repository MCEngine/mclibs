package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.common.log.LogContext;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Function;

/**
 * Knows which player an event is about while the plugins handle it, so what a click in a menu changes is recorded as done by
 * the player who clicked.
 */
final class PlayerContexts implements Listener {

    /** An event inside an event inside an event. Deeper than this, one was never ended. */
    private static final int MAX_DEPTH = 32;

    private record Frame(Event event, LogContext before) {
    }

    private final ThreadLocal<Deque<Frame>> frames = ThreadLocal.withInitial(ArrayDeque::new);

    /** Call it when every plugin runs: this must be the last listener to end an event. */
    void register(Plugin mclibs) {
        listen(mclibs, InventoryClickEvent.class, InventoryClickEvent::getWhoClicked);
        listen(mclibs, InventoryDragEvent.class, InventoryDragEvent::getWhoClicked);
        listen(mclibs, InventoryCloseEvent.class, InventoryCloseEvent::getPlayer);
        listen(mclibs, PlayerInteractEvent.class, PlayerInteractEvent::getPlayer);
        listen(mclibs, PlayerInteractEntityEvent.class, PlayerInteractEntityEvent::getPlayer);
        listen(mclibs, PlayerJoinEvent.class, PlayerJoinEvent::getPlayer);
        listen(mclibs, PlayerQuitEvent.class, PlayerQuitEvent::getPlayer);
        listen(mclibs, BlockBreakEvent.class, BlockBreakEvent::getPlayer);
        listen(mclibs, BlockPlaceEvent.class, BlockPlaceEvent::getPlayer);
        listen(mclibs, EntityDeathEvent.class, death -> death.getEntity().getKiller());
    }

    private <E extends Event> void listen(Plugin mclibs, Class<E> type, Function<E, HumanEntity> player) {
        PluginManager manager = mclibs.getServer().getPluginManager();
        manager.registerEvent(type, this, EventPriority.LOWEST, (listener, event) -> {
            // Some events share their list of listeners with a parent, so others arrive here too.
            if (type.isInstance(event)) {
                begin(event, player.apply(type.cast(event)));
            }
        }, mclibs);
        manager.registerEvent(type, this, EventPriority.MONITOR, (listener, event) -> end(event), mclibs);
    }

    void begin(Event event, HumanEntity player) {
        if (player == null) {
            return;
        }
        Deque<Frame> open = this.frames.get();
        if (open.size() >= MAX_DEPTH) {
            end(open.getLast().event());
        }
        open.push(new Frame(event, LogContext.start(LogActor.player(player.getUniqueId(), player.getName())).enter()));
    }

    void end(Event event) {
        Deque<Frame> open = this.frames.get();
        if (open.stream().noneMatch(frame -> frame.event() == event)) {
            return;
        }
        Frame ended;
        do {
            ended = open.pop();
            ended.before().enter();
        } while (ended.event() != event);
    }
}
