package io.github.mcengine.mclibs.bukkit.scheduler;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;

import java.util.concurrent.CompletableFuture;

/**
 * Runs a plugin's work on the right thread of any server.
 *
 * <p>Spigot and Paper have one main thread. Folia has none: each entity and
 * location belongs to a region with its own thread, and the global region owns
 * the rest. Get one with {@link PlatformSchedulers#create}.</p>
 *
 * <p>Every {@code run} method queues the task, even on the right thread. The
 * {@code execute} methods run it at once when the thread already owns the
 * target.</p>
 */
public interface PlatformScheduler {

    /**
     * Runs a task off every game thread.
     *
     * @param task The task.
     */
    void runAsync(Runnable task);

    /**
     * Repeats a task off every game thread.
     *
     * @param task         The task.
     * @param delayMillis  The wait before the first run.
     * @param periodMillis The time between runs.
     * @return The handle that stops it.
     */
    PlatformTask runAsyncTimer(Runnable task, long delayMillis, long periodMillis);

    /**
     * Runs a task on the thread that owns an entity.
     *
     * @param entity  The entity.
     * @param task    The task.
     * @param retired Runs instead when the entity is gone; may be null. A player who left is gone, also when
     *                they joined again: that is a new entity.
     */
    void runForEntity(Entity entity, Runnable task, Runnable retired);

    /**
     * Runs a task on the thread that owns an entity, or never when it is gone.
     *
     * @param entity The entity.
     * @param task   The task.
     */
    default void runForEntity(Entity entity, Runnable task) {
        runForEntity(entity, task, null);
    }

    /**
     * Runs a task later on the thread that owns an entity, or never when it is
     * gone by then.
     *
     * @param entity     The entity.
     * @param task       The task.
     * @param delayTicks The wait in ticks, at least one.
     */
    void runForEntityLater(Entity entity, Runnable task, long delayTicks);

    /**
     * Runs a task on the thread that owns a location.
     *
     * @param location The location.
     * @param task     The task.
     */
    void runAtLocation(Location location, Runnable task);

    /**
     * Runs a task on the thread that owns the server's global state.
     *
     * @param task The task.
     */
    void runGlobal(Runnable task);

    /**
     * Runs a task later on the thread that owns the server's global state.
     *
     * @param task       The task.
     * @param delayTicks The wait in ticks, at least one.
     */
    void runGlobalLater(Runnable task, long delayTicks);

    /**
     * Repeats a task on the thread that owns the server's global state.
     *
     * @param task        The task.
     * @param delayTicks  The wait before the first run, at least one tick.
     * @param periodTicks The time between runs, at least one tick.
     * @return The handle that stops it.
     */
    PlatformTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks);

    /**
     * Runs a task where a command sender may be touched.
     *
     * @param sender The player, or the console or another sender with no entity.
     * @param task   The task.
     */
    default void runForSender(CommandSender sender, Runnable task) {
        if (sender instanceof Entity entity) {
            runForEntity(entity, task);
        } else {
            runGlobal(task);
        }
    }

    /**
     * Teleports an entity.
     *
     * @param entity The entity.
     * @param target Where to.
     * @return A future holding whether it moved.
     */
    CompletableFuture<Boolean> teleport(Entity entity, Location target);

    /**
     * Reports whether the current thread owns an entity.
     *
     * @param entity The entity.
     * @return True when it may be touched here.
     */
    boolean owns(Entity entity);

    /**
     * Reports whether the current thread owns a location.
     *
     * @param location The location.
     * @return True when its blocks may be touched here.
     */
    boolean owns(Location location);

    /** {@return whether the current thread owns the server's global state} */
    boolean ownsGlobal();

    /**
     * Runs a task for an entity now when this thread owns it, and queues it
     * otherwise.
     *
     * @param entity The entity.
     * @param task   The task.
     */
    default void executeForEntity(Entity entity, Runnable task) {
        if (owns(entity)) {
            task.run();
        } else {
            runForEntity(entity, task);
        }
    }

    /**
     * Runs a task for a location now when this thread owns it, and queues it
     * otherwise.
     *
     * @param location The location.
     * @param task     The task.
     */
    default void executeAtLocation(Location location, Runnable task) {
        if (owns(location)) {
            task.run();
        } else {
            runAtLocation(location, task);
        }
    }

    /**
     * Runs a task on the global state now when this thread owns it, and queues
     * it otherwise.
     *
     * @param task The task.
     */
    default void executeGlobal(Runnable task) {
        if (ownsGlobal()) {
            task.run();
        } else {
            runGlobal(task);
        }
    }

    /** {@return whether the server is Folia, where worlds cannot be loaded or unloaded while it runs} */
    boolean isRegionized();
}
