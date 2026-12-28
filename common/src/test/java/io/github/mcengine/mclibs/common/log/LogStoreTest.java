package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/** Runs on SQLite, and on each other store whose address is in the environment. */
class LogStoreTest {

    private static final long NOW = System.currentTimeMillis();
    private static final UUID SERVER = UUID.randomUUID();
    private static final UUID RUN = UUID.randomUUID();
    private static final UUID STEVE = UUID.randomUUID();
    /** The databases keep the entries of other runs. */
    private static final String SHOP = "Shop" + NOW;

    @TempDir
    Path folder;

    @TestFactory
    List<DynamicTest> everyStoreKeepsTheLog() {
        return Stream.of(
                Optional.of(dynamicTest("sqlite", () -> check(new SqlLogStore("org.sqlite.JDBC",
                        "jdbc:sqlite:" + this.folder.resolve("log.db"), null, null)))),
                store("MCLIBS_TEST_POSTGRES", url -> new SqlLogStore("org.postgresql.Driver", url, null, null)),
                store("MCLIBS_TEST_MYSQL", url -> new SqlLogStore("com.mysql.cj.jdbc.Driver", url, null, null)),
                store("MCLIBS_TEST_MARIADB", url -> new SqlLogStore("com.mysql.cj.jdbc.Driver", url, null, null)),
                store("MCLIBS_TEST_MONGO", url -> new MongoLogStore(url, "mclibs_test")),
                // The address and the key of a running server, with a space between them.
                store("MCLIBS_TEST_CENTRAL", server -> new CentralLogStore(new CentralHttpClient(server.split(" ")[0],
                        server.split(" ")[1], Duration.ofSeconds(10))))).flatMap(Optional::stream).toList();
    }

    private static Optional<DynamicTest> store(String variable, Function<String, LogStore> open) {
        return Optional.ofNullable(System.getenv(variable))
                .map(url -> dynamicTest(variable, () -> check(open.apply(url))));
    }

    private static LogEntry entry(String type, LogCategory category, LogSeverity severity, long at, LogActor actor, UUID player) {
        return new LogEntry(UUID.randomUUID(), SHOP, "1.0.0", type, category, severity, "test", at, SERVER, RUN, player, actor,
                UUID.randomUUID(), Map.of("item.name", "Ünïcode ⚔ 'quoted'"));
    }

    private static void check(LogStore store) {
        LogEntry sold = entry("item.sold", LogCategory.ACTIVITY, LogSeverity.INFO, NOW - 3000, LogActor.player(STEVE, "Steve"), null);
        LogEntry failed = entry("storage.failed", LogCategory.INTEGRITY, LogSeverity.ERROR, NOW - 2000, LogActor.SERVER, STEVE);
        LogEntry alone = entry("item.sold", LogCategory.ACTIVITY, LogSeverity.INFO, NOW - 1000, LogActor.CONSOLE, null);
        LogEntry changed = entry("price.changed", LogCategory.AUDIT, LogSeverity.INFO, NOW - 1000, LogActor.ai(STEVE), null);
        store.record(List.of(sold, failed, alone, changed));
        store.record(List.of(sold, failed));

        assertEquals(List.of(alone, failed, sold), store.find(query(false, null, null, null, null, 10)));
        assertEquals(List.of(changed), store.find(query(true, null, null, null, null, 10)));
        assertEquals(List.of(alone, sold), store.find(query(false, "item.sold", null, null, null, 10)));
        assertEquals(List.of(failed, sold), store.find(query(false, null, STEVE, null, null, 10)), "what a player did or got");
        assertEquals(List.of(failed), store.find(query(false, null, null, LogSeverity.WARNING, null, 10)));
        assertEquals(List.of(), store.find(LogQuery.of("Other" + NOW, false, 0, NOW, 10)));

        pages(store);
        assertEquals(1, store.find(query(true, null, null, null, null, 10)).size());
        store.close();
    }

    /** Many entries of the same millisecond, so only the id decides where a page ends. */
    private static void pages(LogStore store) {
        List<LogEntry> many = Stream.generate(() -> entry("item.seen", LogCategory.ACTIVITY, LogSeverity.DEBUG, NOW - 5000, LogActor.SERVER, null))
                .limit(25).toList();
        store.record(many);
        List<LogEntry> read = new ArrayList<>();
        LogQuery.Cursor before = null;
        for (int page = 0; page < 3; page++) {
            List<LogEntry> next = store.find(query(false, "item.seen", null, null, before, 10));
            read.addAll(next);
            before = LogQuery.Cursor.after(next.getLast());
        }
        assertEquals(25, read.stream().map(LogEntry::id).distinct().count());
        assertEquals(List.of(), store.find(query(false, "item.seen", null, null, before, 10)));

        while (store.prune(false, NOW - 4000) >= LogStore.MAX_PRUNE) {
            // Another run may have left more.
        }
        assertEquals(List.of(), store.find(query(false, "item.seen", null, null, null, 10)));
        assertEquals(3, store.find(query(false, null, null, null, null, 10)).size(), "newer entries stay");
    }

    private static LogQuery query(boolean audit, String type, UUID player, LogSeverity severity, LogQuery.Cursor before, int limit) {
        return new LogQuery(audit, 0, NOW + 1000, SHOP, type, player, SERVER, severity, before, limit);
    }

    @Test
    void pruneDeletesInParts() {
        LogStore store = new SqlLogStore("org.sqlite.JDBC", "jdbc:sqlite:" + this.folder.resolve("many.db"), null, null);
        for (int batch = 0; batch < 6; batch++) {
            int from = batch * LogStore.MAX_BATCH;
            store.record(Stream.iterate(from, i -> i + 1).limit(LogStore.MAX_BATCH)
                    .map(i -> entry("item.seen", LogCategory.ACTIVITY, LogSeverity.INFO, i, LogActor.SERVER, null)).toList());
        }
        assertEquals(LogStore.MAX_PRUNE, store.prune(false, NOW));
        assertEquals(1000, store.prune(false, NOW));
        assertEquals(0, store.prune(false, NOW));
    }

    @Test
    void aDatabaseThatIsAwayIsNoRefusal() {
        LogStore store = new CentralLogStore(new CentralHttpClient("http://localhost:1", "key", Duration.ofSeconds(1)));
        assertThrows(SettingsStoreException.class, () -> store.find(LogQuery.of(null, true, 0, 1, 1)));
    }
}
