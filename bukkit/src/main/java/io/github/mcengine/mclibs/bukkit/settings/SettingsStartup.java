package io.github.mcengine.mclibs.bukkit.settings;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;

/** Opens the settings of every plugin when MCLibs starts. */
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
            SettingsHome.use(SettingsHome.open(mclibs.getConfig(), mclibs.getDataFolder().toPath()));
        } catch (IOException | RuntimeException e) {
            mclibs.getLogger().severe("The settings of the plugins cannot be read, so they will not start. "
                    + "Reason: " + e.getMessage());
        }
    }
}
