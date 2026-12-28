package io.github.mcengine.mclibs.bukkit.scheduler;

import io.github.mcengine.mclibs.bukkit.server.ServerType;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.function.Function;

/**
 * Creates the scheduler that fits the running server.
 */
public final class PlatformSchedulers {

    private static volatile Function<Plugin, PlatformScheduler> factory =
            ServerType.current() == ServerType.FOLIA ? FoliaPlatformScheduler::new : BukkitPlatformScheduler::new;

    private PlatformSchedulers() {
    }

    /**
     * Creates a plugin's scheduler. Call it from {@code onEnable} or later and
     * keep the result.
     *
     * @param plugin The plugin its tasks belong to.
     * @return The scheduler.
     */
    public static PlatformScheduler create(Plugin plugin) {
        return new ContextScheduler(factory.apply(plugin));
    }

    /**
     * Replaces the scheduler that fits the running server.
     *
     * @param replacement Creates a scheduler for a plugin.
     */
    public static void use(Function<Plugin, PlatformScheduler> replacement) {
        factory = Objects.requireNonNull(replacement, "replacement");
    }
}
