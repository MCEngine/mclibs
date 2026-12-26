package io.github.mcengine.mclibs.common.settings;

/**
 * Writes a name as a key of a {@link SettingsStore}. There a dot puts one key below another, so a name with dots, such
 * as that of a file or a repository, needs another sign for it.
 */
public final class StoreKeys {

    private StoreKeys() {
    }

    /**
     * Makes the key of a name.
     *
     * @param name The name.
     * @return The key, without a dot.
     */
    public static String of(String name) {
        return name.replace("%", "%25").replace(".", "%2E");
    }

    /**
     * Reads the name in a key.
     *
     * @param key What {@link #of} returned.
     * @return The name.
     */
    public static String name(String key) {
        return key.replace("%2E", ".").replace("%25", "%");
    }
}
