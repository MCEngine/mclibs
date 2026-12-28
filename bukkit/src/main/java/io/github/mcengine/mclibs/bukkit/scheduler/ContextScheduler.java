package io.github.mcengine.mclibs.bukkit.scheduler;

import io.github.mcengine.mclibs.common.log.LogContext;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;

import java.util.concurrent.CompletableFuture;

/**
 * Remembers for the log who started a task, so what the task changes is recorded as done by that person. A timer works for
 * the server.
 *
 * @param scheduler Runs the tasks.
 */
record ContextScheduler(PlatformScheduler scheduler) implements PlatformScheduler {

    @Override
    public void runAsync(Runnable task) {
        this.scheduler.runAsync(LogContext.keep(task));
    }

    @Override
    public PlatformTask runAsyncTimer(Runnable task, long delayMillis, long periodMillis) {
        return this.scheduler.runAsyncTimer(task, delayMillis, periodMillis);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task, Runnable retired) {
        this.scheduler.runForEntity(entity, LogContext.keep(task), LogContext.keep(retired));
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        this.scheduler.runForEntity(entity, LogContext.keep(task));
    }

    @Override
    public void runForEntityLater(Entity entity, Runnable task, long delayTicks) {
        this.scheduler.runForEntityLater(entity, LogContext.keep(task), delayTicks);
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        this.scheduler.runAtLocation(location, LogContext.keep(task));
    }

    @Override
    public void runGlobal(Runnable task) {
        this.scheduler.runGlobal(LogContext.keep(task));
    }

    @Override
    public void runGlobalLater(Runnable task, long delayTicks) {
        this.scheduler.runGlobalLater(LogContext.keep(task), delayTicks);
    }

    @Override
    public PlatformTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        return this.scheduler.runGlobalTimer(task, delayTicks, periodTicks);
    }

    @Override
    public void runForSender(CommandSender sender, Runnable task) {
        this.scheduler.runForSender(sender, LogContext.keep(task));
    }

    @Override
    public CompletableFuture<Boolean> teleport(Entity entity, Location target) {
        return this.scheduler.teleport(entity, target);
    }

    @Override
    public boolean owns(Entity entity) {
        return this.scheduler.owns(entity);
    }

    @Override
    public boolean owns(Location location) {
        return this.scheduler.owns(location);
    }

    @Override
    public boolean ownsGlobal() {
        return this.scheduler.ownsGlobal();
    }

    @Override
    public void executeForEntity(Entity entity, Runnable task) {
        this.scheduler.executeForEntity(entity, LogContext.keep(task));
    }

    @Override
    public void executeAtLocation(Location location, Runnable task) {
        this.scheduler.executeAtLocation(location, LogContext.keep(task));
    }

    @Override
    public void executeGlobal(Runnable task) {
        this.scheduler.executeGlobal(LogContext.keep(task));
    }

    @Override
    public boolean isRegionized() {
        return this.scheduler.isRegionized();
    }
}
