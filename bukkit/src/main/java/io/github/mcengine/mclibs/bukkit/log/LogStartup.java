package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.common.log.LogStore;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Supplier;

/** Opens the log for every plugin when MCLibs starts, and closes it when it stops. */
public final class LogStartup {

    private LogStartup() {
    }

    /**
     * Opens the log. A plugin works without it, so a problem is only told.
     *
     * @param mclibs MCLibs.
     * @param store  Opens the database.
     * @param local  Opens what this server keeps for itself.
     */
    public static void open(JavaPlugin mclibs, Supplier<LogStore> store, Supplier<LocalStore> local) {
        PluginLogs.forget();
        LogHome.use(null);
        LogSettings settings = LogSettings.of(mclibs.getConfig());
        if (!settings.enabled()) {
            return;
        }
        try {
            LogHome home = new LogHome(settings, store.get(), local.get(), mclibs.getLogger());
            LogHome.use(home);
            home.start(() -> HourlySummary.record(mclibs, home));
            ServerEntries.register(mclibs);
        } catch (RuntimeException e) {
            mclibs.getLogger().severe("The plugins record no log. Reason: " + e.getMessage());
        }
    }

    /** Stores what waits. Entries that come later are lost. */
    public static void close() {
        LogHome home = LogHome.current();
        LogHome.use(null);
        PluginLogs.forget();
        if (home != null) {
            home.close();
        }
    }
}
