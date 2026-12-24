package io.github.mcengine.mclibs.bukkit.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.CompletableFuture;

/**
 * The scheduler of Spigot and Paper, where the main thread owns everything.
 */
final class BukkitPlatformScheduler implements PlatformScheduler {

    private static final long MILLIS_PER_TICK = 50L;

    private final Plugin plugin;
    private final BukkitScheduler scheduler;

    BukkitPlatformScheduler(Plugin plugin) {
        this.plugin = plugin;
        this.scheduler = plugin.getServer().getScheduler();
    }

    @Override
    public void runAsync(Runnable task) {
        this.scheduler.runTaskAsynchronously(this.plugin, task);
    }

    @Override
    public PlatformTask runAsyncTimer(Runnable task, long delayMillis, long periodMillis) {
        BukkitTask handle = this.scheduler.runTaskTimerAsynchronously(this.plugin, task,
                atLeastOne(delayMillis / MILLIS_PER_TICK), atLeastOne(periodMillis / MILLIS_PER_TICK));
        return handle::cancel;
    }

    @Override
    public void runForEntity(Entity entity, Runnable task, Runnable retired) {
        this.scheduler.runTask(this.plugin, () -> runUnlessGone(entity, task, retired));
    }

    @Override
    public void runForEntityLater(Entity entity, Runnable task, long delayTicks) {
        this.scheduler.runTaskLater(this.plugin, () -> runUnlessGone(entity, task, null), atLeastOne(delayTicks));
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        runGlobal(task);
    }

    @Override
    public void runGlobal(Runnable task) {
        this.scheduler.runTask(this.plugin, task);
    }

    @Override
    public void runGlobalLater(Runnable task, long delayTicks) {
        this.scheduler.runTaskLater(this.plugin, task, atLeastOne(delayTicks));
    }

    @Override
    public PlatformTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask handle = this.scheduler.runTaskTimer(this.plugin, task, atLeastOne(delayTicks),
                atLeastOne(periodTicks));
        return handle::cancel;
    }

    @Override
    public CompletableFuture<Boolean> teleport(Entity entity, Location target) {
        CompletableFuture<Boolean> moved = new CompletableFuture<>();
        Runnable move = () -> {
            try {
                moved.complete(entity.teleport(target));
            } catch (RuntimeException e) {
                moved.completeExceptionally(e);
            }
        };
        if (owns(entity)) {
            move.run();
        } else {
            runForEntity(entity, move, () -> moved.complete(false));
        }
        return moved;
    }

    @Override
    public boolean owns(Entity entity) {
        return ownsGlobal();
    }

    @Override
    public boolean owns(Location location) {
        return ownsGlobal();
    }

    @Override
    public boolean ownsGlobal() {
        return Bukkit.isPrimaryThread();
    }

    @Override
    public boolean isRegionized() {
        return false;
    }

    /** Matches Folia, which retires the task of an entity that left. A dead player is still there. */
    private static void runUnlessGone(Entity entity, Runnable task, Runnable retired) {
        if (entity instanceof Player player ? isConnected(player) : entity.isValid()) {
            task.run();
        } else if (retired != null) {
            retired.run();
        }
    }

    /**
     * {@code isOnline} looks the player up by id, so it is also true for the object of an old connection after a
     * rejoin. Items put into or taken from that object are lost or doubled.
     */
    private static boolean isConnected(Player player) {
        return player.getServer().getPlayer(player.getUniqueId()) == player;
    }

    private static long atLeastOne(long ticks) {
        return Math.max(1L, ticks);
    }
}
