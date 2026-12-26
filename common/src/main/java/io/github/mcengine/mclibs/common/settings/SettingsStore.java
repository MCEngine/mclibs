package io.github.mcengine.mclibs.common.settings;

import java.util.Map;

/**
 * Keeps the changed settings of every plugin, each as JSON under its path, such as
 * {@code queue.workers}. Every function blocks, and throws {@link SettingsStoreException} when the
 * store cannot be reached.
 */
public interface SettingsStore {

    /** The longest path, in characters. */
    int MAX_PATH = 190;

    /**
     * Reads the settings of a plugin.
     *
     * @param plugin The plugin name.
     * @return JSON by path.
     */
    Map<String, String> read(String plugin);

    /**
     * Saves one setting. What was saved below its path is gone, because the new value replaces it.
     *
     * @param plugin The plugin name.
     * @param path   The path.
     * @param json   The value.
     */
    void write(String plugin, String path, String json);

    /**
     * Forgets a setting and everything below its path, so the default counts again.
     *
     * @param plugin The plugin name.
     * @param path   The path.
     */
    void delete(String plugin, String path);
}
