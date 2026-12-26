package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.disk.DiskFolder;
import io.github.mcengine.mclibs.common.disk.StoredFolder;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The database of this server alone. It is always SQLite, in {@code local.db} in the folder of MCLibs,
 * so it works while the shared database is away. No plugin needs a file of its own.
 */
public final class LocalData {

    private static final String FILE = "local.db";
    private static final Map<String, DiskFolder> FILES = new ConcurrentHashMap<>();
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
        return store(plugin.getName());
    }

    /**
     * Finds the text files of a plugin: notes, reports and what its AI writes. They are texts in the local database,
     * so the folder of the plugin stays empty. The people of the server read them with {@code /mclibs files}.
     *
     * @param plugin The plugin.
     * @return Its text files.
     */
    public static DiskFolder files(Plugin plugin) {
        return FILES.computeIfAbsent(plugin.getName(), name -> new StoredFolder(store(name + ":files")));
    }

    private static LocalStore store(String owner) {
        SettingsStore open = current;
        if (open == null) {
            throw new IllegalStateException("MCLibs could not open its local database. See its messages above.");
        }
        return new LocalStore(open, owner);
    }

    static void open(Path folder) {
        FILES.clear();
        current = new SqlSettingsStore("org.sqlite.JDBC", "jdbc:sqlite:" + folder.resolve(FILE), null, null);
    }
}
