package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcengine.mclibs.common.log.SqlLogStore;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PluginLogsTest {

    private static final UUID STEVE = UUID.randomUUID();

    @TempDir
    Path folder;

    private final YamlConfiguration config = new YamlConfiguration();

    @AfterEach
    void tearDown() {
        LogStartup.close();
    }

    private JavaPlugin plugin(String name) {
        Player steve = mock(Player.class);
        when(steve.getName()).thenReturn("Steve");
        Server server = mock(Server.class);
        when(server.getPlayer(STEVE)).thenReturn(steve);
        when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
        JavaPlugin plugin = mock(JavaPlugin.class);
        when(plugin.getName()).thenReturn(name);
        when(plugin.getServer()).thenReturn(server);
        when(plugin.getConfig()).thenReturn(this.config);
        when(plugin.getLogger()).thenReturn(Logger.getLogger(name));
        when(plugin.getDescription()).thenReturn(new PluginDescriptionFile(name, "1.2.3", "Main"));
        return plugin;
    }

    private SqlLogStore store() {
        return new SqlLogStore("org.sqlite.JDBC", "jdbc:sqlite:" + this.folder.resolve("log.db"), null, null);
    }

    private void open() {
        LogStartup.open(plugin("MCLibs"), this::store, () -> new LocalStore(new SqlSettingsStore("org.sqlite.JDBC",
                "jdbc:sqlite:" + this.folder.resolve("local.db"), null, null), "MCLibs"));
    }

    private List<LogEntry> stored() {
        LogStartup.close();
        return store().find(LogQuery.of("Shop", false, 0, Long.MAX_VALUE - 1, 100)).reversed();
    }

    @Test
    void keepsWhatAPluginRecordsWithTheNamesOfPlayers() {
        open();
        JavaPlugin shop = plugin("Shop");
        PluginLogs.enable(shop, "shop", "shop");
        PluginLogs.of(shop).record(LogDraft.activity("item.sold").player(STEVE).with("amount", 3));
        shop.getLogger().warning("Low stock");
        PluginLogs.disabled(shop);
        shop.getLogger().warning("Not any more");

        List<LogEntry> entries = stored();
        assertEquals(List.of("plugin.started", "item.sold", "log.warning", "plugin.stopped"), entries.stream().map(LogEntry::type)
                .sorted(java.util.Comparator.comparingInt(List.of("plugin.started", "item.sold", "log.warning", "plugin.stopped")::indexOf)).toList());
        LogEntry sold = entries.stream().filter(entry -> entry.type().equals("item.sold")).findFirst().orElseThrow();
        assertEquals("{player=Steve, amount=3}", sold.attributes().toString());
        assertEquals("1.2.3", sold.pluginVersion());
    }

    @Test
    void aServerKeepsItsIdOverARestart() {
        open();
        UUID first = LogHome.current().serverId();
        LogStartup.close();
        open();
        assertEquals(first, LogHome.current().serverId());
    }

    @Test
    void aPluginWorksWhenTheLogIsTurnedOff() {
        this.config.set("log.enabled", false);
        open();
        JavaPlugin shop = plugin("Shop");
        PluginLogs.enable(shop, "shop", "shop");
        PluginLogs.of(shop).record(LogDraft.activity("item.sold"));
        assertThrows(CompletionException.class, () -> PluginLogs.entries(LogQuery.of("Shop", false, 0, 1, 1)).join());
        assertEquals(List.of(), stored());
    }

    @Test
    void aToolIsRecordedAsTheAiOfThePlayer() {
        List<LogEntry> entries = new ArrayList<>();
        PluginLog log = PluginLog.to(entries::add);
        AgentTool tool = new RecordedTool(new FunctionTool("shop_sell", "Sells.", "{}", "shop", "shop.sell", false, (arguments, caller) -> {
            log.record(LogDraft.audit("item.sold"));
            return CompletableFuture.completedFuture("Sold.");
        }), log);
        assertEquals("Sold.", tool.execute(Map.of("item", "my secret"), ToolCaller.player(STEVE)).join());
        assertEquals(List.of("ai", "ai"), entries.stream().map(entry -> entry.actor().type()).toList());
        assertEquals(STEVE, entries.getFirst().actor().id());
        assertEquals(entries.getFirst().correlationId(), entries.getLast().correlationId());
        assertEquals("item", entries.getLast().attributes().get("arguments"));
        assertTrue(entries.stream().noneMatch(entry -> entry.attributes().toString().contains("secret")));
    }

    @Test
    void aLineIsEasyToRead() {
        List<LogEntry> entries = new ArrayList<>();
        PluginLog.to(entries::add).record(LogDraft.integrity("storage.failed").with("operation", "sell"));
        assertTrue(LogView.line(entries.getFirst(), true).endsWith(" Test storage.failed (error): operation sell"));
    }
}
