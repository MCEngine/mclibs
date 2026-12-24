package io.github.mcengine.mclibs.bukkit.scheduler;

import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.function.Function;

/**
 * Creates the scheduler that fits the running server.
 */
public final class PlatformSchedulers {

    /** The class only Folia and its forks have. */
    private static final String FOLIA_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    private static volatile Function<Plugin, PlatformScheduler> factory =
            isFolia() ? FoliaPlatformScheduler::new : BukkitPlatformScheduler::new;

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
        return factory.apply(plugin);
    }

    /**
     * Replaces the scheduler that fits the running server.
     *
     * @param replacement Creates a scheduler for a plugin.
     */
    public static void use(Function<Plugin, PlatformScheduler> replacement) {
        factory = Objects.requireNonNull(replacement, "replacement");
    }

    private static boolean isFolia() {
        try {
            Class.forName(FOLIA_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
