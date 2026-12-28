package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.common.log.LogContext;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerContextsTest {

    private final PlayerContexts contexts = new PlayerContexts();

    private static Player player(String name) {
        Player player = mock(Player.class);
        when(player.getName()).thenReturn(name);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    private static String actor() {
        return LogContext.current().actor().name();
    }

    @Test
    void anEventInsideAnotherOneGivesTheContextBack() {
        Event click = mock(Event.class);
        Event close = mock(Event.class);
        this.contexts.begin(click, player("Steve"));
        this.contexts.begin(close, player("Alex"));
        assertEquals("Alex", actor());
        this.contexts.end(close);
        assertEquals("Steve", actor());
        this.contexts.end(click);
        assertEquals(LogActor.SERVER, LogContext.current().actor());
    }

    @Test
    void anEventWithoutAPlayerChangesNothing() {
        Event click = mock(Event.class);
        Event death = mock(Event.class);
        this.contexts.begin(click, player("Steve"));
        this.contexts.begin(death, null);
        this.contexts.end(death);
        assertEquals("Steve", actor());
        this.contexts.end(click);
    }

    @Test
    void anEventThatNeverEndedIsForgotten() {
        LogContext nobody = LogContext.current();
        Event outer = mock(Event.class);
        this.contexts.begin(outer, player("Steve"));
        for (int i = 0; i < 100; i++) {
            this.contexts.begin(mock(Event.class), player("Alex"));
        }
        this.contexts.end(outer);
        Event last = mock(Event.class);
        this.contexts.begin(last, player("Alex"));
        this.contexts.end(last);
        this.contexts.end(outer);
        assertEquals("Alex", actor());
        nobody.enter();
    }
}
