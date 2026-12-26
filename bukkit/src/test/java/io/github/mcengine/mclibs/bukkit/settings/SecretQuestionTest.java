package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class SecretQuestionTest {

    private final Player player = mock(Player.class);
    private final UUID id = UUID.randomUUID();

    @Test
    void takesOneLineAndHidesIt() {
        CompletableFuture<Optional<String>> answer = ask();
        AsyncPlayerChatEvent line = say("hunter2");
        assertTrue(line.isCancelled());
        assertFalse(line.getMessage().contains("hunter2"));
        assertEquals(Optional.of("hunter2"), answer.join());
        assertFalse(say("hello").isCancelled());
    }

    @Test
    void cancelGivesNoAnswer() {
        CompletableFuture<Optional<String>> answer = ask();
        say("Cancel");
        assertEquals(Optional.empty(), answer.join());
    }

    private CompletableFuture<Optional<String>> ask() {
        when(this.player.getUniqueId()).thenReturn(this.id);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(this.id)).thenReturn(this.player);
            return SecretQuestion.INSTANCE.ask(ToolCaller.player(this.id), "the token");
        }
    }

    private AsyncPlayerChatEvent say(String text) {
        AsyncPlayerChatEvent event = new AsyncPlayerChatEvent(true, this.player, text, Set.of());
        SecretQuestion.INSTANCE.onChat(event);
        return event;
    }
}
