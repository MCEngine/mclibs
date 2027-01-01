package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.bukkit.log.LogStartup;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.TimeoutException;

/** Opens the settings and the log of every plugin when MCLibs starts, and closes them when it stops. */
public final class SettingsStartup {

    private SettingsStartup() {
    }

    /**
     * Opens the database and starts to listen for the secrets people type. When it fails, MCLibs goes on
     * and the plugins that need settings do not start.
     *
     * @param mclibs MCLibs.
     */
    public static void open(JavaPlugin mclibs) {
        SettingsHome.use(null);
        mclibs.saveDefaultConfig();
        mclibs.getServer().getPluginManager().registerEvents(SecretQuestion.INSTANCE, mclibs);
        try {
            Path folder = mclibs.getDataFolder().toPath();
            LocalData.open(folder);
            SettingsHome.use(SettingsHome.open(mclibs.getConfig(), folder));
            PluginSettings.loadOwn(mclibs, SharedAgentDefaults.YAML);
        } catch (IOException | RuntimeException e) {
            mclibs.getLogger().severe("The settings of the plugins cannot be read, so they will not start. "
                    + "Reason: " + e.getMessage());
        }
        LogStartup.open(mclibs, () -> SettingsHome.logStore(mclibs.getConfig(), mclibs.getDataFolder().toPath()), () -> LocalData.of(mclibs));
    }

    /**
     * Waits for settings that are not saved yet.
     *
     * @param mclibs MCLibs.
     */
    public static void close(JavaPlugin mclibs) {
        try {
            SettingWrites.finish();
        } catch (TimeoutException e) {
            mclibs.getLogger().severe("The database did not answer, so the last changed settings are lost.");
        }
        // Last, because the settings above are recorded too.
        LogStartup.close();
    }
}
