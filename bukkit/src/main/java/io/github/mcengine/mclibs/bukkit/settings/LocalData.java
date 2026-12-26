package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;

/**
 * The database of this server alone. It is always SQLite, in {@code local.db} in the folder of MCLibs,
 * so it works while the shared database is away. No plugin needs a file of its own.
 */
public final class LocalData {

    private static final String FILE = "local.db";
    private static volatile SettingsStore current;

    private LocalData() {
    }

    /**
     * Finds what a plugin keeps on this server.
     *
     * @param plugin The plugin.
     * @return Its texts.
     */
    public static LocalStore of(Plugin plugin) {
        SettingsStore open = current;
        if (open == null) {
            throw new IllegalStateException("MCLibs could not open its local database. See its messages above.");
        }
        return new LocalStore(open, plugin.getName());
    }

    static void open(Path folder) {
        current = new SqlSettingsStore("org.sqlite.JDBC", "jdbc:sqlite:" + folder.resolve(FILE), null, null);
    }
}
