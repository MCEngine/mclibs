package io.github.mcengine.mclibs.bukkit.server;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerTypeTest {

    @Test
    void tellsTheServersApartByTheirClasses() {
        assertEquals(ServerType.SPIGOT, ServerType.detect(Set.<String>of()::contains));
        assertEquals(ServerType.PAPER, ServerType.detect(Set.of(ServerType.PAPER_CLASS)::contains));
        assertEquals(ServerType.FOLIA,
                ServerType.detect(Set.of(ServerType.PAPER_CLASS, ServerType.FOLIA_CLASS)::contains));
    }

    @Test
    void findsTheRealPaperClass() {
        assertEquals(ServerType.PAPER, ServerType.current(), "the tests run with the Paper classes of the Folia API");
    }
}
