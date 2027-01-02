package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.settings.SettingsCipher;
import io.github.mcengine.mclibs.common.settings.SettingsStore;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PluginSettingsTest {

    private static final String DEFAULTS = """
            database:
              # sqlite, mysql or central.
              type: sqlite
              mysql:
                host: localhost
                port: 3306
                password: ""
            central_server:
              url: ""
              token: ""
            queue:
              # How many work at once.
              workers: 2
            currencies:
              coin:
                name: Coin
              gem:
                name: Gem
            """;

    @TempDir
    Path folder;

    private final Map<String, String> rows = new HashMap<>();
    private final YamlConfiguration config = new YamlConfiguration();
    private final JavaPlugin plugin = mock(JavaPlugin.class);

    @BeforeEach
    void setUp() throws IOException {
        when(this.plugin.getName()).thenReturn("Shop");
        when(this.plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(this.plugin.getDataFolder()).thenReturn(this.folder.toFile());
        when(this.plugin.getConfig()).thenReturn(this.config);
        home("");
    }

    @Test
    void readsTheDefaultsThenTheDatabaseThenThisServer() throws IOException {
        home("local: {Shop: {queue: {workers: 9}}}");
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(9, this.config.getInt("queue.workers"));

        home("");
        settings = PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(2, this.config.getInt("queue.workers"));
        settings.set("queue.workers", "5");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(5, this.config.getInt("queue.workers"));
        settings.reset("queue.workers");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(2, this.config.getInt("queue.workers"));
    }

    @Test
    void nothingInAnOldFileCounts() {
        this.config.set("queue.workers", 7);
        this.config.set("old_key", "x");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(2, this.config.getInt("queue.workers"));
        assertFalse(this.config.contains("old_key"));
    }

    @Test
    void refusesWhatDoesNotFit() {
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        assertThrows(IllegalArgumentException.class, () -> settings.set("queue.workers", "many"));
        assertThrows(IllegalArgumentException.class, () -> settings.set("nothing.here", 1));
    }

    @Test
    void blankTextForANewEntryStaysText() {
        assertEquals("", SettingValues.fit("", null));
        assertThrows(IllegalArgumentException.class, () -> SettingValues.fit("", 5));
    }

    @Test
    void aSecretIsNeverStoredInPlainText() {
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        settings.set("central_server", Map.of("url", "https://a.example", "token", "hunter2"));
        assertFalse(this.rows.toString().contains("hunter2"));
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals("hunter2", this.config.getString("central_server.token"));
    }

    @Test
    void aBlockThatWasSavedWholeHasNoOtherEntries() {
        PluginSettings.load(this.plugin, DEFAULTS).set("currencies", Map.of("coin", Map.of("name", "Coin")));
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(Set.of("coin"), currencies());
    }

    @Test
    void anEntryCanBeRemovedAndComesBackAfterAReset() {
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        assertThrows(IllegalArgumentException.class, () -> settings.remove("currencies"));
        settings.remove("currencies.gem");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(Set.of("coin"), currencies());
        settings.reset("currencies.gem");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(Set.of("coin", "gem"), currencies());
    }

    @Test
    void aChangeCountsAtOnceAndIsSavedInOrder() throws TimeoutException {
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        settings.change("queue.workers", 3);
        settings.change("queue.workers", 4);
        settings.change("currencies.ruby", Map.of("name", "Ruby"));
        settings.change("currencies.gem", null);
        assertEquals(4, this.config.getInt("queue.workers"));
        assertEquals("Ruby", this.config.getString("currencies.ruby.name"));
        assertEquals(Set.of("coin", "ruby"), currencies());
        SettingWrites.finish();
        assertEquals("4", this.rows.get("queue.workers"));
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals(Set.of("coin", "ruby"), currencies());
        assertThrows(IllegalArgumentException.class, () -> settings.change("queue.workers", "many"));
    }

    @Test
    void manySettingsAreFolded() {
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        for (int i = 0; i < 60; i++) {
            settings.set("currencies.c" + i, Map.of("name", "C"));
        }
        String all = SettingsView.show(settings, "");
        assertTrue(all.contains("currencies: 62 entries"), all);
        assertTrue(all.contains("queue.workers = 2"), all);
        assertFalse(all.contains("currencies.c1"), all);
        assertTrue(SettingsView.show(settings, "currencies").contains("currencies.c1.name = \"C\""));
    }

    private Set<String> currencies() {
        return this.config.getConfigurationSection("currencies").getKeys(false);
    }

    @Test
    void aPluginUsesTheDatabaseOfMclibs() throws IOException {
        home("database: {type: mariadb, mysql: {host: db.example, database: network, password: hunter2}}");
        PluginSettings settings = PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals("mysql", this.config.getString("database.type"));
        assertEquals("db.example", this.config.getString("database.mysql.host"));
        assertEquals("hunter2", this.config.getString("database.mysql.password"));

        settings.set("database.type", "sqlite");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals("sqlite", this.config.getString("database.type"), "its own choice wins");
    }

    @Test
    void aPluginKeepsItsDatabaseWhenItCannotUseTheSharedOne() throws IOException {
        home("database: {type: mongodb, mongodb: {uri: 'mongodb://db.example'}}");
        PluginSettings.load(this.plugin, DEFAULTS);
        assertEquals("sqlite", this.config.getString("database.type"));
    }

    @Test
    void theToolsNeverShowOrTakeASecret() {
        PluginSettings.load(this.plugin, DEFAULTS).set("central_server.token", "hunter2");
        List<AgentTool> tools = SettingsTools.of("Shop", "shop.settings");
        AgentTool read = tools.get(0);
        AgentTool change = tools.get(1);
        assertEquals("shop_change_setting", change.getName());
        assertTrue(change.needsConfirmation());

        String shown = read.execute(Map.of(), ToolCaller.SERVER).join();
        assertFalse(shown.contains("hunter2"), shown);
        assertTrue(shown.contains("central_server.token = set, hidden"), shown);
        assertTrue(shown.contains("queue.workers = 2  # How many work at once."), shown);

        Map<String, Object> whole = Map.of("path", "central_server", "value", "{\"token\":\"other\"}");
        assertTrue(change.execute(whole, ToolCaller.SERVER).join().startsWith("Refused"));
        assertTrue(change.execute(Map.of("path", "database.mysql.password", "value", "x"), ToolCaller.SERVER).join().startsWith("Refused"));
        assertTrue(change.execute(Map.of("path", "queue.workers", "value", "7"), ToolCaller.SERVER).join().startsWith("Saved"));
        assertEquals("7", this.rows.get("queue.workers"));
        assertTrue(change.execute(Map.of("path", "currencies.gem", "value", "null"), ToolCaller.SERVER).join().startsWith("Removed"));
    }

    @Test
    void aDatabaseTakesOnlyTheKeyItWasMadeWith() throws IOException {
        this.rows.clear();
        SettingsStore store = new Rows(this.rows);
        Path first = this.folder.resolve("first.key");
        SettingsHome.cipher(store, first);
        SettingsHome.cipher(store, first);

        Path second = this.folder.resolve("second.key");
        assertThrows(IllegalStateException.class, () -> SettingsHome.cipher(store, second));
        assertFalse(Files.exists(second), "no wrong key is made");
        SettingsCipher.open(second);
        assertThrows(IllegalStateException.class, () -> SettingsHome.cipher(store, second));
    }

    private void home(String mclibs) throws IOException {
        YamlConfiguration own = new YamlConfiguration();
        try {
            own.loadFromString(mclibs);
        } catch (InvalidConfigurationException e) {
            throw new IOException(e);
        }
        SettingsHome.use(new SettingsHome(new Rows(this.rows), SettingsCipher.open(this.folder.resolve("settings.key")), own));
    }

    /** Holds the settings of one plugin. */
    private record Rows(Map<String, String> rows) implements SettingsStore {

        @Override
        public Map<String, String> read(String plugin) {
            return Map.copyOf(this.rows);
        }

        @Override
        public void write(String plugin, String path, String json) {
            delete(plugin, path);
            this.rows.put(path, json);
        }

        @Override
        public void delete(String plugin, String path) {
            this.rows.keySet().removeIf(key -> key.equals(path) || key.startsWith(path + '.'));
        }
    }

    @Test
    void everyPluginReadsTheSharedModelsFromTheDatabase() throws IOException {
        when(this.plugin.getName()).thenReturn("MCLibs");
        this.config.set("database.password", "kept");
        PluginSettings.loadOwn(this.plugin, SharedAgentDefaults.YAML);
        PluginSettings.of("MCLibs").orElseThrow().set("agents.text", "OpenAI:GPT-5");
        assertEquals("OpenAI:GPT-5", AgentsConfig.shared().model(Modality.TEXT));
        assertEquals(AgentsSettings.GLOBAL, AgentsConfig.shared().model(Modality.IMAGE));
        assertEquals("kept", this.config.getString("database.password"));
    }
}
