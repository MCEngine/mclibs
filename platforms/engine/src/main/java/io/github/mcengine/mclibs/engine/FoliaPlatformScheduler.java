package io.github.mcengine.mclibs.engine;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The scheduler of Folia, where each region has its own thread.
 */
final class FoliaPlatformScheduler implements PlatformScheduler {

    private final Plugin plugin;
    private final Server server;

    FoliaPlatformScheduler(Plugin plugin) {
        this.plugin = plugin;
        this.server = plugin.getServer();
    }

    @Override
    public void runAsync(Runnable task) {
        this.server.getAsyncScheduler().runNow(this.plugin, scheduled -> task.run());
    }

    @Override
    public PlatformTask runAsyncTimer(Runnable task, long delayMillis, long periodMillis) {
        ScheduledTask handle = this.server.getAsyncScheduler().runAtFixedRate(this.plugin, scheduled -> task.run(),
                atLeastOne(delayMillis), atLeastOne(periodMillis), TimeUnit.MILLISECONDS);
        return handle::cancel;
    }

    @Override
    public void runForEntity(Entity entity, Runnable task, Runnable retired) {
        ScheduledTask handle = entity.getScheduler().run(this.plugin, scheduled -> task.run(), retired);
        // Folia answers null, and never calls retired, when the entity is already gone.
        if (handle == null && retired != null) {
            retired.run();
        }
    }

    @Override
    public void runForEntityLater(Entity entity, Runnable task, long delayTicks) {
        entity.getScheduler().runDelayed(this.plugin, scheduled -> task.run(), null, atLeastOne(delayTicks));
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        this.server.getRegionScheduler().execute(this.plugin, location, task);
    }

    @Override
    public void runGlobal(Runnable task) {
        this.server.getGlobalRegionScheduler().execute(this.plugin, task);
    }

    @Override
    public void runGlobalLater(Runnable task, long delayTicks) {
        this.server.getGlobalRegionScheduler().runDelayed(this.plugin, scheduled -> task.run(), atLeastOne(delayTicks));
    }

    @Override
    public PlatformTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask handle = this.server.getGlobalRegionScheduler().runAtFixedRate(this.plugin,
                scheduled -> task.run(), atLeastOne(delayTicks), atLeastOne(periodTicks));
        return handle::cancel;
    }

    @Override
    public CompletableFuture<Boolean> teleport(Entity entity, Location target) {
        return entity.teleportAsync(target);
    }

    @Override
    public boolean owns(Entity entity) {
        return Bukkit.isOwnedByCurrentRegion(entity);
    }

    @Override
    public boolean owns(Location location) {
        return Bukkit.isOwnedByCurrentRegion(location);
    }

    @Override
    public boolean ownsGlobal() {
        return Bukkit.isGlobalTickThread();
    }

    @Override
    public boolean isRegionized() {
        return true;
    }

    private static long atLeastOne(long value) {
        return Math.max(1L, value);
    }
}
