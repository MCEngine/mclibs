package io.github.mcengine.mclibs.engine;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Carries the shared classes. Its only work is to pick the Folia scheduler when
 * the server is Folia, while it loads, so every dependent plugin finds it ready.
 */
public final class MCLibsPlugin extends JavaPlugin {

    /** The class only Folia and its forks have. */
    private static final String FOLIA_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    @Override
    public void onLoad() {
        try {
            Class.forName(FOLIA_CLASS);
            PlatformSchedulers.use(FoliaPlatformScheduler::new);
        } catch (ClassNotFoundException e) {
            // Spigot and Paper keep the default scheduler.
        }
    }
}
