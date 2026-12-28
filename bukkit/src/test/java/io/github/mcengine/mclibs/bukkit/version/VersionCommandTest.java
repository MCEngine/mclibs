package io.github.mcengine.mclibs.bukkit.version;

import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VersionCommandTest {

    private final List<String> ran = new ArrayList<>();
    private final CommandSender admin = mock(CommandSender.class);
    private final CommandSender player = mock(CommandSender.class);
    private final VersionCommand command = new VersionCommand(
            (sender, cmd, label, args) -> this.ran.add(String.join(" ", args)),
            (sender, cmd, label, args) -> List.of("own"), "x.version", sender -> this.ran.add("CHECK"));

    VersionCommandTest() {
        when(this.admin.hasPermission("x.version")).thenReturn(true);
    }

    @Test
    void takesOnlyTheWholeSubcommand() {
        for (String input : new String[] {"Version Check", "version", "version 2", "version check now", "other"}) {
            this.command.onCommand(this.admin, null, "x", input.split(" "));
        }
        this.command.onCommand(this.admin, null, "x", new String[0]);

        assertEquals(List.of("CHECK", "version", "version 2", "version check now", "other", ""), this.ran);
    }

    @Test
    void refusesWithoutThePermission() {
        this.command.onCommand(this.player, null, "x", new String[] {"version", "check"});

        assertEquals(List.of(), this.ran);
        verify(this.player).sendMessage(contains("x.version"));
    }

    @Test
    void theHelpNamesItOnlyToWhoMayUseItAndOnlyWithoutAnOwnHelp() {
        VersionCommand bare = new VersionCommand((sender, cmd, label, args) -> false, null, "x.version", sender -> { });

        assertTrue(bare.onCommand(this.admin, null, "x", new String[] {"help"}));
        assertTrue(bare.onCommand(this.player, null, "x", new String[] {"help"}));
        assertFalse(bare.onCommand(this.player, null, "x", new String[0]));
        verify(this.admin).sendMessage(contains("/x version check"));
        verify(this.player, never()).sendMessage(anyString());

        this.command.onCommand(this.admin, null, "x", new String[] {"help"});
        verify(this.admin).sendMessage(anyString());
    }

    @Test
    void completesBesideThePluginsOwnWords() {
        assertEquals(List.of("own", "version"), complete(this.admin, "ve"));
        assertEquals(List.of("own", "check"), complete(this.admin, "version", ""));
        assertEquals(List.of("own"), complete(this.admin, "other", ""));
        assertEquals(List.of("own"), complete(this.player, "ve"));
    }

    private List<String> complete(CommandSender sender, String... args) {
        return this.command.onTabComplete(sender, null, "x", args);
    }
}
