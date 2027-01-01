package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.settings.SettingsCipher;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.security.GeneralSecurityException;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The settings of one plugin. The plugin declares the defaults in its code, as YAML text with a comment
 * for each, and what differs is in the database of MCLibs, so servers that share it share their
 * settings. A plugin has no {@code config.yml}.
 *
 * <p>{@link #load} puts everything into {@link JavaPlugin#getConfig()}, so a plugin reads its settings
 * from there as it always did. Never call {@code saveConfig}: it would write a file.</p>
 */
public final class PluginSettings {

    private static final Map<String, PluginSettings> LOADED = new ConcurrentHashMap<>();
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
     * place of {@code saveDefaultConfig}, and again to reload.
     *
     * <p>It blocks, and throws when the database cannot be reached: a plugin that ran on defaults
     * could harm the data of a network.</p>
     *
     * @param plugin   The plugin.
     * @param defaults Every setting with its default, as YAML with a comment above each. The AI reads the comments.
     * @return Its settings.
     */
    public static PluginSettings load(JavaPlugin plugin, String defaults) {
        PluginSettings settings = new PluginSettings(plugin, SettingsHome.current(), parse(plugin, defaults));
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();
        ignoreFile(plugin, config);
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
     * Loads the settings of MCLibs itself. Its {@code config.yml} stays, because it names the database.
     *
     * @param mclibs   MCLibs.
     * @param defaults As for {@link #load}.
     */
    static void loadOwn(JavaPlugin mclibs, String defaults) {
        PluginSettings settings = new PluginSettings(mclibs, SettingsHome.current(), parse(mclibs, defaults));
        settings.fill(mclibs.getConfig());
        LOADED.put(mclibs.getName(), settings);
    }

    /** The server reads a {@code config.yml} that an old version left. Nothing in it may count. */
    private static void ignoreFile(JavaPlugin plugin, FileConfiguration config) {
        Set.copyOf(config.getKeys(false)).forEach(key -> config.set(key, null));
        if (new File(plugin.getDataFolder(), "config.yml").isFile()) {
            plugin.getLogger().warning("The config.yml in the folder of this plugin is of an old version and is not used."
                    + " Delete it: it may hold a password or a key.");
        }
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

    /** {@return the names of the plugins that loaded settings} */
    static Set<String> plugins() {
        return Set.copyOf(LOADED.keySet());
    }

    /** {@return the paths of the settings that count now} */
    Set<String> paths() {
        return this.plugin.getConfig().getKeys(true);
    }

    /** {@return the defaults, with a comment for each setting} */
    FileConfiguration defaults() {
        return this.defaults;
    }

    /**
     * Reads the settings from the database again, so also what another server that shares it changed. The settings in
     * use stay as they are. It blocks, so call it off the game threads.
     *
     * @return The settings as the next start will read them.
     */
    public FileConfiguration saved() {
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
        Object fitted = fit(path, value);
        recorded(path, fitted, () -> store(path, fitted));
    }

    /**
     * Changes a setting at once: {@link JavaPlugin#getConfig()} has it when this returns, and the database a moment
     * later. For a plugin that changes its own settings, such as a menu. Another server that shares the database
     * reads it at its next start.
     *
     * @param path  Its path.
     * @param value The value, as for {@link #set}; null to remove it, see {@link #remove}.
     * @return Completes when it is saved. A failure is logged.
     * @throws IllegalArgumentException When there is no such setting or the value does not fit.
     */
    public CompletableFuture<Void> change(String path, Object value) {
        if (value == null) {
            requireKnown(path);
            this.plugin.getConfig().set(path, null);
            return save(path, () -> remove(path));
        }
        Object fitted = fit(path, value);
        put(this.plugin.getConfig(), path, fitted);
        return save(path, () -> recorded(path, fitted, () -> store(path, fitted)));
    }

    private CompletableFuture<Void> save(String path, Runnable write) {
        return SettingWrites.add(write).whenComplete((done, error) -> {
            if (error != null) {
                this.plugin.getLogger().severe("The setting '" + path + "' was not saved, so it is lost at the next stop: "
                        + ErrorText.of(error));
            }
        });
    }

    /**
     * Removes an entry, such as one currency, also when it is a default. {@link #reset} brings a default back.
     *
     * @param path Its path, with at least one dot.
     * @throws IllegalArgumentException When there is no such setting.
     */
    public void remove(String path) {
        requireKnown(path);
        if (path.indexOf('.') < 0) {
            throw new IllegalArgumentException("Only an entry inside a block can be removed.");
        }
        recorded(path, null, () -> this.home.store().write(this.plugin.getName(), path, SettingValues.toJson(null)));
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
        recorded(path, this.defaults.get(path), () -> this.home.store().delete(this.plugin.getName(), path));
    }

    private void recorded(String path, Object after, Runnable write) {
        String before = shown(path, saved().get(path));
        write.run();
        PluginLogs.of(this.plugin).record(LogDraft.audit("setting.changed").source("settings").with("setting", path)
                .with("before", before).with("after", shown(path, after)));
    }

    /** {@return a value for the log, which never holds a credential} */
    private static String shown(String path, Object value) {
        Object plain = SettingValues.plain(value);
        return plain == null ? "(none)" : hasSecret(path, plain) ? "(hidden)" : SettingValues.toJson(plain);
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

    private static YamlConfiguration parse(JavaPlugin plugin, String text) {
        YamlConfiguration defaults = new YamlConfiguration();
        try {
            defaults.loadFromString(text);
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("The default settings of " + plugin.getName() + " cannot be read.", e);
        }
        return defaults;
    }
}
