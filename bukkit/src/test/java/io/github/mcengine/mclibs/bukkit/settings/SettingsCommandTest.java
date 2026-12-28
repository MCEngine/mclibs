package io.github.mcengine.mclibs.bukkit.settings;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SettingsCommandTest {

    private final SettingsCommand command = new SettingsCommand();
    private final CommandSender sender = mock(CommandSender.class);

    @Test
    void needsThePermission() {
        assertTrue(run("settings", "get", "Nobody"));
        verify(this.sender).sendMessage(contains(SettingsCommand.PERMISSION));
        assertEquals(List.of(), complete("settings", ""));
    }

    @Test
    void guidesAPersonThroughTheWords() {
        when(this.sender.hasPermission(SettingsCommand.PERMISSION)).thenReturn(true);
        assertTrue(run("settings"));
        verify(this.sender).sendMessage(contains("/mclibs settings set <plugin>"));
        assertTrue(run("settings", "get", "Nobody"));
        verify(this.sender).sendMessage(contains("no plugin 'Nobody'"));
        assertEquals(List.of("settings"), complete("s"));
        assertEquals(List.of("secret", "set"), complete("settings", "se"));
        assertEquals(List.of(), complete("version", ""));
    }

    @Test
    void theHelpNamesEachGroupOnlyToWhoMayUseIt() {
        when(this.sender.hasPermission("x.token")).thenReturn(true);
        CommandGroup token = new CommandGroup("token", "x.token", List.of("token list"), (who, args) -> null,
                args -> List.of(), this.command, this.command);

        assertFalse(token.onCommand(this.sender, mock(Command.class), "mclibs", new String[] {"help"}));
        verify(this.sender).sendMessage(contains("/mclibs token list"));
        verify(this.sender, never()).sendMessage(contains("settings"));
    }

    private boolean run(String... args) {
        return this.command.onCommand(this.sender, mock(Command.class), "mclibs", args);
    }

    private List<String> complete(String... args) {
        return this.command.onTabComplete(this.sender, mock(Command.class), "mclibs", args);
    }
}
