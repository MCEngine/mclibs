package io.github.mcengine.mclibs.bukkit;

import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Carries the shared classes. Every dependent plugin lists MCLibs under {@code depend}.
 */
public final class MCLibsPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        if (!PostQuantumTls.available()) {
            getLogger().warning("This Java has no post-quantum key exchange for HTTPS. Use Java 25.0.5 or newer.");
        }
        PluginVersions.enable(this, "mclibs", "mcengine.mclibs.command.version");
    }
}
