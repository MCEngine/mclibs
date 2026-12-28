package io.github.mcengine.mclibs.bukkit;

import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.settings.FilesCommand;
import io.github.mcengine.mclibs.bukkit.settings.SettingsCommand;
import io.github.mcengine.mclibs.bukkit.settings.SettingsStartup;
import io.github.mcengine.mclibs.bukkit.settings.TokenCommand;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Carries the shared classes and opens the settings of every plugin. Every dependent plugin lists
 * MCLibs under {@code depend}.
 */
public final class MCLibsPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        if (!PostQuantumTls.available()) {
            getLogger().warning("This Java has no post-quantum key exchange for HTTPS. Use Java 25.0.5 or newer.");
        }
        SettingsStartup.open(this);
        SettingsCommand.enable(this, "mclibs");
        FilesCommand.enable(this, "mclibs");
        TokenCommand.enable(this, "mclibs");
        PluginVersions.enable(this, "mclibs", "mcengine.mclibs.command.version");
        PluginLogs.enable(this, "mclibs", "mcengine.mclibs.command");
    }

    @Override
    public void onDisable() {
        SettingsStartup.close(this);
    }
}
