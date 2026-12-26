package io.github.mcengine.mclibs.bukkit.agent;

import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AgentCommandTest {

    private final List<String> ran = new ArrayList<>();
    private final AgentChat chat = mock(AgentChat.class);
    private final CommandSender player = mock(CommandSender.class);

    AgentCommandTest() {
        when(this.player.hasPermission("x.command.ask")).thenReturn(true);
        when(this.player.hasPermission("x.command.chat")).thenReturn(true);
    }

    @Test
    void handsTheTextToTheChatOfThePlugin() {
        run(this.player, this.chat, "ASK", "what", "is", "this?");
        run(this.player, this.chat, "chat");
        run(this.player, this.chat, "chat", "hello");
        run(this.player, this.chat, "list");
        run(this.player, this.chat);

        verify(this.chat).ask(this.player, "Shop", "what is this?");
        verify(this.chat).chat(this.player, "Shop", "");
        verify(this.chat).chat(this.player, "Shop", "hello");
        assertEquals(List.of("list", ""), this.ran);
    }

    @Test
    void refusesWithoutThePermissionTheTextOrTheChat() {
        CommandSender guest = mock(CommandSender.class);
        run(guest, this.chat, "ask", "hello");
        run(this.player, this.chat, "ask");
        run(this.player, null, "chat", "hello");

        verify(guest).sendMessage(contains("x.command.ask"));
        verify(this.player).sendMessage(contains("/x ask <text>"));
        verify(this.player).sendMessage(contains("MCAgentsChat"));
        verifyNoInteractions(this.chat);
    }

    @Test
    void theHelpNamesThemOnlyWhereTheyWork() {
        CommandSender guest = mock(CommandSender.class);
        run(this.player, this.chat, "help");
        run(guest, this.chat, "help");
        run(guest, null, "help");

        assertEquals(List.of("help", "help", "help"), this.ran);
        verify(this.player).sendMessage(contains("/x ask <text>"));
        verify(this.player).sendMessage(contains("/x chat [text]"));
        verify(guest, never()).sendMessage(anyString());
    }

    @Test
    void completesBesideThePluginsOwnWords() {
        assertEquals(List.of("own", "ask", "chat"), complete(this.player, this.chat, ""));
        assertEquals(List.of("own", "chat"), complete(this.player, this.chat, "c"));
        assertEquals(List.of("own"), complete(this.player, null, ""));
        assertEquals(List.of("own"), complete(mock(CommandSender.class), this.chat, ""));
        assertEquals(List.of(), complete(this.player, this.chat, "ask", ""));
        assertEquals(List.of("own"), complete(this.player, this.chat, "list", ""));
    }

    private void run(CommandSender sender, AgentChat running, String... args) {
        command(running).onCommand(sender, null, "x", args);
    }

    private List<String> complete(CommandSender sender, AgentChat running, String... args) {
        return command(running).onTabComplete(sender, null, "x", args);
    }

    private AgentCommand command(AgentChat running) {
        return new AgentCommand((sender, cmd, label, args) -> this.ran.add(String.join(" ", args)),
                (sender, cmd, label, args) -> List.of("own"), "Shop", "x.command", () -> Optional.ofNullable(running));
    }
}
