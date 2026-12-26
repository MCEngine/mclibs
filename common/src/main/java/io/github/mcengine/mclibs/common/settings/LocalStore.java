package io.github.mcengine.mclibs.common.settings;

import java.util.Map;

/**
 * Texts that one plugin keeps in the local database of its server, such as items that wait for the
 * shared database, or what belongs to this server alone. Every function blocks, and throws
 * {@link SettingsStoreException} when the database cannot be used.
 */
public final class LocalStore {

    private final SettingsStore store;
    private final String plugin;

    /**
     * @param store  The local database.
     * @param plugin The plugin name; its texts are apart from those of other plugins.
     */
    public LocalStore(SettingsStore store, String plugin) {
        this.store = store;
        this.plugin = plugin;
    }

    /** {@return every text by its key} */
    public Map<String, String> read() {
        return this.store.read(this.plugin);
    }

    /**
     * Saves a text, in place of the one it replaces.
     *
     * @param key  The key, at most {@value SettingsStore#MAX_PATH} characters. {@code a.b} is below {@code a}, and
     *             saving or deleting {@code a} deletes it.
     * @param text The text.
     */
    public void write(String key, String text) {
        if (key.isEmpty() || key.length() > SettingsStore.MAX_PATH) {
            throw new IllegalArgumentException("A key has 1 to " + SettingsStore.MAX_PATH + " characters");
        }
        this.store.write(this.plugin, key, text);
    }

    /**
     * Deletes a text and those below its key.
     *
     * @param key The key.
     */
    public void delete(String key) {
        this.store.delete(this.plugin, key);
    }
}
