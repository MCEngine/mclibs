package io.github.mcengine.mclibs.engine;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Carries the shared classes. It picks the Folia scheduler when the server is Folia. Every dependent
 * plugin lists MCLibs under {@code depend}, so it enables later and finds the scheduler ready.
 */
public final class MCLibsPlugin extends JavaPlugin {

    /** The class only Folia and its forks have. */
    private static final String FOLIA_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    @Override
    public void onEnable() {
        try {
            Class.forName(FOLIA_CLASS);
            PlatformSchedulers.use(FoliaPlatformScheduler::new);
        } catch (ClassNotFoundException e) {
            // Spigot and Paper keep the default scheduler.
        }
        PluginVersions.enable(this, "mclibs", "mcengine.mclibs.command.version");
    }
}
