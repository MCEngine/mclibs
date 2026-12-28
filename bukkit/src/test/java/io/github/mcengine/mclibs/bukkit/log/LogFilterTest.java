package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogSeverity;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogFilterTest {

    private static final long NOW = 1_000_000_000_000L;
    private static final UUID STEVE = UUID.randomUUID();

    private static LogFilter parse(String plugin, String... words) {
        return LogFilter.parse(List.of(words), false, plugin, name -> STEVE, NOW);
    }

    @Test
    void readsTheFiltersInAnyOrder() {
        LogFilter filter = parse("Shop", "3", "player:Steve", "severity:Error", "type:item.sold", "since:12h");
        assertEquals(3, filter.page());
        assertEquals(30, filter.query().limit());
        assertEquals(STEVE, filter.query().playerId());
        assertEquals(LogSeverity.ERROR, filter.query().minSeverity());
        assertEquals("item.sold", filter.query().type());
        assertEquals(NOW - Duration.ofHours(12).toMillis(), filter.query().from());
    }

    @Test
    void aPluginReadsOnlyItsOwnLog() {
        assertEquals("Shop", parse("Shop", "plugin:Bank").query().plugin());
        assertEquals("Bank", parse(null, "plugin:Bank").query().plugin());
    }

    @Test
    void tellsWhatMakesNoSense() {
        for (String word : List.of("0", "51", "Steve", "since:soon", "severity:loud", "server:1", "colour:red")) {
            assertThrows(IllegalArgumentException.class, () -> parse("Shop", word), word);
        }
    }
}
