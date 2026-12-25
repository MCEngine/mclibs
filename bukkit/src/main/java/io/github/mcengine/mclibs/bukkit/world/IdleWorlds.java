package io.github.mcengine.mclibs.bukkit.world;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Finds loaded worlds that no player was in for a while, so a plugin can unload them.
 * Folia cannot unload a world, so nothing happens there.
 */
public final class IdleWorlds {

    private static final long CHECK_TICKS = 100L;

    private final PlatformScheduler scheduler;
    private final Duration idle;
    private final Predicate<World> watched;
    private final Consumer<World> unload;

    /** When each empty world was first seen empty, in {@link System#nanoTime()}. */
    private final Map<UUID, Long> emptySince = new HashMap<>();

    private PlatformTask task;

    /**
     * @param scheduler the scheduler of your plugin
     * @param idle      how long a world may stay empty; zero never unloads
     * @param watched   whether a world is yours to unload
     * @param unload    unloads a world, on the global thread; called again after the same time if the world stays loaded
     */
    public IdleWorlds(PlatformScheduler scheduler, Duration idle, Predicate<World> watched, Consumer<World> unload) {
        this.scheduler = scheduler;
        this.idle = idle;
        this.watched = watched;
        this.unload = unload;
    }

    /** Starts looking, every five seconds. */
    public void start() {
        if (task == null && idle.isPositive() && !scheduler.isRegionized()) {
            task = scheduler.runGlobalTimer(() -> check(System.nanoTime()), CHECK_TICKS, CHECK_TICKS);
        }
    }

    /** Stops looking. */
    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    void check(long now) {
        List<World> empty = Bukkit.getWorlds().stream()
                .filter(world -> world.getPlayers().isEmpty() && watched.test(world))
                .toList();
        emptySince.keySet().retainAll(empty.stream().map(World::getUID).toList());
        for (World world : empty) {
            long since = emptySince.computeIfAbsent(world.getUID(), id -> now);
            if (now - since >= idle.toNanos()) {
                emptySince.put(world.getUID(), now);
                unload.accept(world);
            }
        }
    }
}
