package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.settings.SettingsCipher;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The settings of one plugin. The defaults are in {@code settings.yml} inside its jar, with a comment
 * for each, and what differs is in the database of MCLibs, so servers that share it share their
 * settings. A plugin has no {@code config.yml}.
 *
 * <p>{@link #load} puts everything into {@link JavaPlugin#getConfig()}, so a plugin reads its settings
 * from there as it always did. Never call {@code saveConfig}: it would write a file.</p>
 */
public final class PluginSettings {

    private static final Map<String, PluginSettings> LOADED = new ConcurrentHashMap<>();
    private static final String DEFAULTS = "settings.yml";
    private static final String OLD_FILE = "config.yml";
    /** Marks a value that is encrypted. */
    private static final String ENCRYPTED = "$encrypted";

    private final JavaPlugin plugin;
    private final SettingsHome home;
    private final YamlConfiguration defaults;

    PluginSettings(JavaPlugin plugin, SettingsHome home, YamlConfiguration defaults) {
        this.plugin = plugin;
        this.home = home;
        this.defaults = defaults;
    }

    /**
     * Reads the settings into {@link JavaPlugin#getConfig()}. Call it first in {@code onEnable}, in
     * place of {@code saveDefaultConfig}, and again to reload. A {@code config.yml} that is in the
     * folder of the plugin moves into the database.
     *
     * <p>It blocks, and throws when the database cannot be reached: a plugin that ran on defaults
     * could harm the data of a network.</p>
     *
     * @param plugin The plugin.
     * @return Its settings.
     */
    public static PluginSettings load(JavaPlugin plugin) {
        PluginSettings settings = new PluginSettings(plugin, SettingsHome.current(), readDefaults(plugin));
        settings.moveOldFile();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();
        settings.fill(config);
        config.setDefaults(settings.defaults);
        LOADED.put(plugin.getName(), settings);
        if (settings.home.isShared() && settings.defaults.isSet("database.type")
                && settings.home.sharedDatabase(settings.defaults).isEmpty()) {
            plugin.getLogger().warning("This plugin cannot use the database type of MCLibs, so its data is in "
                    + config.getString("database.type") + '.');
        }
        return settings;
    }

    /**
     * Finds the settings of a plugin that loaded them.
     *
     * @param plugin The plugin name.
     * @return The settings, empty when it loaded none.
     */
    public static Optional<PluginSettings> of(String plugin) {
        return Optional.ofNullable(LOADED.get(plugin));
    }

    /** {@return the defaults, with a comment for each setting} */
    FileConfiguration defaults() {
        return this.defaults;
    }

    /** {@return the settings as the next start will read them} */
    FileConfiguration saved() {
        YamlConfiguration view = new YamlConfiguration();
        fill(view);
        return view;
    }

    /**
     * Saves a setting. It counts after the plugin started again.
     *
     * @param path  Its path, such as {@code queue.workers}.
     * @param value The value: a text, a number, true or false, a list, or a map for a whole block.
     * @throws IllegalArgumentException When there is no such setting or the value does not fit.
     */
    public void set(String path, Object value) {
        store(path, fit(path, value));
    }

    /** {@return the value as it would be saved} */
    Object fit(String path, Object value) {
        requireKnown(path);
        return SettingValues.fit(value, this.defaults.get(path));
    }

    /**
     * Takes a setting, and all below its path, back to the default.
     *
     * @param path Its path.
     * @throws IllegalArgumentException When there is no such setting.
     */
    public void reset(String path) {
        requireKnown(path);
        this.home.store().delete(this.plugin.getName(), path);
    }

    private void requireKnown(String path) {
        if (!this.defaults.isSet(path.split("\\.", 2)[0]) || !path.matches("[^.\\s]+(\\.[^.\\s]+)*")
                || path.length() > SettingsStore.MAX_PATH) {
            throw new IllegalArgumentException("There is no setting '" + path + "'.");
        }
    }

    private void store(String path, Object value) {
        // A secret inside a block is saved apart, so it is never in plain text.
        if (value instanceof Map<?, ?> block && block.keySet().stream().anyMatch(key -> hasSecret(path + '.' + key, block.get(key)))) {
            this.home.store().delete(this.plugin.getName(), path);
            block.forEach((key, entry) -> store(path + '.' + key, entry));
            return;
        }
        boolean secret = SettingValues.isSecret(path) && value instanceof String text && !text.isEmpty();
        this.home.store().write(this.plugin.getName(), path, SettingValues.toJson(secret
                ? Map.of(ENCRYPTED, this.home.cipher().encrypt((String) value, this.plugin.getName(), path)) : value));
    }

    /** {@return whether a value is a credential, or a block with one in it} */
    static boolean hasSecret(String path, Object value) {
        return value instanceof Map<?, ?> block
                ? block.keySet().stream().anyMatch(key -> hasSecret(path + '.' + key, block.get(key)))
                : SettingValues.isSecret(path) && value instanceof String;
    }

    private Object read(String path, String json) {
        Object value = SettingValues.fromJson(json);
        if (!(value instanceof Map<?, ?> map) || !(map.get(ENCRYPTED) instanceof String encrypted)) {
            return value;
        }
        try {
            return this.home.cipher().decrypt(encrypted, this.plugin.getName(), path);
        } catch (GeneralSecurityException e) {
            this.plugin.getLogger().severe("The secret setting '" + path + "' cannot be read with the settings.key of this"
                    + " server. Servers that share a database need the same settings.key in the MCLibs folder.");
            return "";
        }
    }

    /** Fills in the defaults and the shared database, then what the database holds, then what counts on this server only. */
    private void fill(ConfigurationSection target) {
        Map<String, String> stored = this.home.store().read(this.plugin.getName());
        for (String top : this.defaults.getKeys(false)) {
            // A block that was saved whole has only the entries it was saved with.
            if (!stored.containsKey(top)) {
                put(target, top, SettingValues.plain(this.defaults.get(top)));
            }
        }
        if (!stored.containsKey("database") && !stored.containsKey("database.type")) {
            this.home.sharedDatabase(this.defaults).forEach((path, value) -> put(target, path, value));
        }
        // Blocks before what is in them.
        stored.keySet().stream().sorted(Comparator.comparingInt(String::length))
                .forEach(path -> put(target, path, read(path, stored.get(path))));
        this.home.local(this.plugin.getName()).forEach((path, value) -> put(target, path, value));
    }

    private static void put(ConfigurationSection target, String path, Object value) {
        if (value instanceof Map<?, ?> block) {
            target.createSection(path, block);
        } else {
            target.set(path, value);
        }
    }

    /** Saves what differs from the defaults in a {@code config.yml}, and puts the file aside. */
    private void moveOldFile() {
        Path file = this.plugin.getDataFolder().toPath().resolve(OLD_FILE);
        if (!Files.exists(file) || this.defaults.getKeys(false).isEmpty()) {
            return;
        }
        YamlConfiguration old = new YamlConfiguration();
        try {
            old.load(file.toFile());
            for (String top : old.getKeys(false)) {
                if (this.defaults.isSet(top)) {
                    move(top, old.get(top));
                }
            }
            Files.move(file, file.resolveSibling(OLD_FILE + ".moved"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not move " + file + " into the database: " + e.getMessage(), e);
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException(file + " is no valid YAML, so it was not moved into the database: " + e.getMessage(), e);
        }
        this.plugin.getLogger().warning("The settings of " + OLD_FILE + " are in the database now. The old file is "
                + OLD_FILE + ".moved: check your settings, then delete it, because it may hold passwords.");
    }

    private void move(String path, Object value) {
        Object standard = this.defaults.get(path);
        if (value instanceof ConfigurationSection block && standard instanceof ConfigurationSection known
                && known.getKeys(false).containsAll(block.getKeys(false)) && !isOpen(known)) {
            block.getKeys(false).forEach(key -> move(path + '.' + key, block.get(key)));
        } else if (!SettingValues.toJson(value).equals(SettingValues.toJson(standard))) {
            store(path, SettingValues.plain(value));
        }
    }

    /** A block of blocks, such as the currencies, lists things, so one that is not in the file was deleted. */
    private static boolean isOpen(ConfigurationSection block) {
        List<String> keys = List.copyOf(block.getKeys(false));
        return keys.size() > 1 && keys.stream().allMatch(block::isConfigurationSection)
                && keys.stream().map(key -> block.getConfigurationSection(key).getKeys(false)).distinct().count() == 1;
    }

    private static YamlConfiguration readDefaults(JavaPlugin plugin) {
        YamlConfiguration defaults = new YamlConfiguration();
        try (InputStream resource = plugin.getResource(DEFAULTS)) {
            if (resource != null) {
                defaults.load(new InputStreamReader(resource, StandardCharsets.UTF_8));
            }
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("The " + DEFAULTS + " of " + plugin.getName() + " cannot be read.", e);
        }
        return defaults;
    }
}
