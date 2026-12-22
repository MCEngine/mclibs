package io.github.mcengine.mclibs.bukkit.scheduler;

/**
 * A repeating task that can be stopped.
 */
@FunctionalInterface
public interface PlatformTask {

    /** Stops the task. Stopping it twice does nothing. */
    void cancel();
}
