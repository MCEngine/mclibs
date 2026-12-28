package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.log.CentralLogStore;
import io.github.mcengine.mclibs.common.log.LogStore;
import io.github.mcengine.mclibs.common.log.MongoLogStore;
import io.github.mcengine.mclibs.common.log.SqlLogStore;
import io.github.mcengine.mclibs.common.settings.CentralSettingsStore;
import io.github.mcengine.mclibs.common.settings.MongoSettingsStore;
import io.github.mcengine.mclibs.common.settings.SettingsCipher;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import io.github.mcengine.mclibs.common.sql.JdbcUrls;
import org.bukkit.configuration.ConfigurationSection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * What the settings of every plugin share.
 *
 * @param store  Where they are kept.
 * @param cipher Encrypts the secret ones.
 * @param config The {@code config.yml} of MCLibs.
 */
record SettingsHome(SettingsStore store, SettingsCipher cipher, ConfigurationSection config) {

    private static final String CENTRAL = "central";
    private static final String SQLITE = "sqlite";
    private static final String KEY_FILE = "settings.key";
    /** Where the database keeps a text that only the right key decrypts. */
    private static final String OWNER = "MCLibs";
    private static final String PROOF = "settings_key";
    private static volatile SettingsHome current;

    static SettingsHome current() {
        SettingsHome open = current;
        if (open == null) {
            throw new IllegalStateException("MCLibs could not open its settings database. See its messages above.");
        }
        return open;
    }

    static void use(SettingsHome home) {
        current = home;
    }

    /**
     * Opens the database that {@code config.yml} names.
     *
     * @param config The {@code config.yml} of MCLibs.
     * @param folder The folder of MCLibs.
     * @return What every plugin shares.
     * @throws IOException           When the key file cannot be read or written.
     * @throws IllegalStateException When the database belongs to another key.
     */
    static SettingsHome open(ConfigurationSection config, Path folder) throws IOException {
        Files.createDirectories(folder);
        SettingsStore store = store(config, folder);
        return new SettingsHome(store, cipher(store, folder.resolve(KEY_FILE)), config);
    }

    /**
     * Opens the key and makes sure it is the one of the first server that used this database. Two keys in
     * one database would leave each server with secrets it cannot read.
     */
    static SettingsCipher cipher(SettingsStore store, Path file) throws IOException {
        String proof = store.read(OWNER).get(PROOF);
        if (proof != null && !Files.exists(file)) {
            throw new IllegalStateException("another server made this database. Copy its MCLibs/" + KEY_FILE + " to " + file);
        }
        SettingsCipher cipher = SettingsCipher.open(file);
        if (proof == null) {
            store.write(OWNER, PROOF, cipher.encrypt(PROOF, OWNER, PROOF));
            return cipher;
        }
        try {
            cipher.decrypt(proof, OWNER, PROOF);
            return cipher;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("another server made this database with another key. Replace " + file
                    + " with its " + KEY_FILE, e);
        }
    }

    // A lambda for MongoDB, because naming its class alone already loads the driver.
    private static SettingsStore store(ConfigurationSection config, Path folder) {
        return open(config, folder.resolve(config.getString("database.sqlite.file", "settings.db")), SqlSettingsStore::new,
                (uri, database) -> new MongoSettingsStore(uri, database), CentralSettingsStore::new);
    }

    /** The log has a file of its own with SQLite, so writing it never holds up the settings. */
    static LogStore logStore(ConfigurationSection config, Path folder) {
        return open(config, folder.resolve("log.db"), SqlLogStore::new, (uri, database) -> new MongoLogStore(uri, database), CentralLogStore::new);
    }

    @FunctionalInterface
    private interface SqlStore<T> {
        T open(String driver, String url, String username, String password);
    }

    private static <T> T open(ConfigurationSection config, Path file, SqlStore<? extends T> sql,
                              BiFunction<String, String, ? extends T> mongo, Function<CentralHttpClient, ? extends T> central) {
        String type = type(config);
        String at = "database." + type + '.';
        String host = config.getString(at + "host", "localhost");
        String database = config.getString(at + "database", "mclibs");
        String username = config.getString(at + "username", "");
        String password = config.getString(at + "password", "");
        boolean ssl = config.getBoolean(at + "ssl");
        return switch (type) {
            case SQLITE -> sql.open("org.sqlite.JDBC", "jdbc:sqlite:" + file, null, null);
            case "mysql" -> sql.open("com.mysql.cj.jdbc.Driver",
                    JdbcUrls.mysql(host, config.getInt(at + "port", 3306), database, ssl), username, password);
            case "postgresql" -> sql.open("org.postgresql.Driver",
                    JdbcUrls.postgresql(host, config.getInt(at + "port", 5432), database, ssl), username, password);
            case "mongodb" -> mongo.apply(config.getString(at + "uri", ""), database);
            case CENTRAL -> central.apply(new CentralHttpClient(config.getString("central_server.url", ""),
                    config.getString("central_server.token", ""),
                    Duration.ofSeconds(Math.max(1, config.getInt("central_server.timeout_seconds", 30)))));
            default -> throw new IllegalArgumentException("There is no database.type '" + type
                    + "'. Use sqlite, mysql, postgresql, mongodb or central.");
        };
    }

    private static String type(ConfigurationSection config) {
        String type = config.getString("database.type", SQLITE).trim().toLowerCase(Locale.ROOT);
        return type.equals("mariadb") ? "mysql" : type;
    }

    /** {@return whether MCLibs uses a database that several servers can share} */
    boolean isShared() {
        return !type(this.config).equals(SQLITE);
    }

    /** {@return the settings of this server only, by path} */
    Map<String, Object> local(String plugin) {
        ConfigurationSection own = this.config.getConfigurationSection("local." + plugin);
        Map<String, Object> settings = new HashMap<>();
        if (own != null) {
            own.getKeys(true).stream().filter(path -> !own.isConfigurationSection(path))
                    .forEach(path -> settings.put(path, own.get(path)));
        }
        return settings;
    }

    /**
     * Points a plugin that names no database of its own at the one MCLibs uses, so a network sets it once.
     *
     * @param defaults The defaults of the plugin, which show what it can use.
     * @return The settings by path; empty for SQLite and for a database the plugin cannot use.
     */
    Map<String, Object> sharedDatabase(ConfigurationSection defaults) {
        String type = type(this.config);
        Map<String, Object> settings = new LinkedHashMap<>();
        if (!isShared() || !defaults.isSet("database.type")) {
            return settings;
        }
        if (type.equals(CENTRAL)) {
            copy(settings, defaults, "central_server.url", "central_server.url", "central.MCCENTRAL_SERVER_URL");
            copy(settings, defaults, "central_server.token", "central_server.token", "central.MCCENTRAL_SERVER_API_KEY");
        } else {
            String at = "database." + type + '.';
            for (String name : new String[] {"host", "port", "username", "password"}) {
                copy(settings, defaults, at + name, at + name);
            }
            copy(settings, defaults, at + "ssl", at + "ssl", at + "require_tls");
            copy(settings, defaults, at + "uri", at + "uri", at + "connection_string");
            if (!type.equals("mongodb")) {
                // MongoDB makes a database by itself, so there each plugin keeps its own.
                copy(settings, defaults, at + "database", at + "database");
            }
        }
        if (!settings.isEmpty()) {
            settings.put("database.type", type);
        }
        return settings;
    }

    private void copy(Map<String, Object> settings, ConfigurationSection defaults, String from, String... names) {
        for (String name : names) {
            if (defaults.isSet(name) && this.config.isSet(from)) {
                settings.put(name, this.config.get(from));
            }
        }
    }
}
