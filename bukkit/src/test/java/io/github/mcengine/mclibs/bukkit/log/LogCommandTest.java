package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogCommandTest {

    private static final UUID STEVE = UUID.randomUUID();

    private final List<LogEntry> entries = new ArrayList<>();
    private final PluginLog log = PluginLog.to(this.entries::add);
    private final Player player = mock(Player.class);
    private final Command command = mock(Command.class);
    private final CommandExecutor executor = (sender, typed, label, args) -> !args[0].equals("log") && !args[0].equals("help");
    private final TabCompleter completer = (sender, typed, label, args) -> args.length == 1 ? List.of("password") : List.of("set");
    private LogCommand logged;

    @BeforeEach
    void setUp() {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn("Shop");
        when(plugin.getServer()).thenReturn(mock(Server.class));
        when(this.command.getName()).thenReturn("shop");
        when(this.player.getUniqueId()).thenReturn(STEVE);
        when(this.player.getName()).thenReturn("Steve");
        this.logged = new LogCommand(this.executor, this.completer, this.log, new LogReader(plugin, "shop.log"));
    }

    private boolean run(String... args) {
        return this.logged.onCommand(this.player, this.command, "shop", args);
    }

    @Test
    void aWordThePluginDoesNotOfferIsHidden() {
        assertTrue(run("password", "set", "hunter2"));
        LogEntry used = this.entries.getFirst();
        assertEquals("command.used", used.type());
        assertEquals("shop password set ?", used.attributes().get("command"));
        assertEquals("Steve", used.actor().name());
    }

    @Test
    void aFailedCommandIsRecordedAndStillFails() {
        LogCommand broken = new LogCommand((sender, typed, label, args) -> {
            throw new IllegalStateException("secret");
        }, null, this.log, this.logged.reader());
        assertThrows(IllegalStateException.class, () -> broken.onCommand(this.player, this.command, "shop", new String[] {"a"}));
        assertEquals("failed", this.entries.getFirst().attributes().get("result"));
        assertFalse(this.entries.getFirst().attributes().toString().contains("secret"));
    }

    @Test
    void onlyWhoMayReadTheLogHearsOfIt() {
        assertFalse(run("help"));
        verify(this.player, never()).sendMessage(anyString());
        assertEquals(List.of("password"), this.logged.onTabComplete(this.player, this.command, "shop", new String[] {""}));
        assertTrue(run("log", "events"));
        verify(this.player).sendMessage(contains("shop.log"));

        when(this.player.hasPermission("shop.log")).thenReturn(true);
        assertTrue(run("help"));
        verify(this.player).sendMessage(contains("/shop log audit"));
        assertEquals(List.of("password", "log"), this.logged.onTabComplete(this.player, this.command, "shop", new String[] {""}));
        assertTrue(this.logged.onTabComplete(this.player, this.command, "shop", new String[] {"log", "events", "sev"}).contains("severity:error"));
        assertFalse(this.logged.reader().reads("status"), "only MCLibs shows it");
    }

    @Test
    void aSecondCommandIsOnlyRecorded() {
        LogCommand second = new LogCommand(this.executor, null, this.log, null);
        assertFalse(second.onCommand(this.player, this.command, "pay", new String[] {"log"}));
        assertEquals(null, second.onTabComplete(this.player, this.command, "pay", new String[] {"log", ""}));
        assertEquals("shop ?", this.entries.getFirst().attributes().get("command"));
    }

    @Test
    void anotherWordAfterLogBelongsToThePlugin() {
        assertFalse(run("log", "oak"));
        verify(this.player, never()).sendMessage(anyString());
    }
}
