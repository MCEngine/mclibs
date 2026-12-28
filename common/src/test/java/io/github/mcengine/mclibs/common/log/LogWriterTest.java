package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogWriterTest {

    private static final class FakeStore implements LogStore {
        private final List<LogEntry> stored = new ArrayList<>();
        private boolean away;
        private boolean refuses;

        @Override
        public void record(List<LogEntry> entries) {
            if (this.away) {
                throw new SettingsStoreException("away", null);
            }
            if (this.refuses) {
                throw new LogRefusedException("never", null);
            }
            this.stored.addAll(entries);
        }

        @Override
        public List<LogEntry> find(LogQuery query) {
            return List.of();
        }

        @Override
        public int prune(boolean audit, long before) {
            return 0;
        }

        private List<String> types() {
            return this.stored.stream().map(LogEntry::type).toList();
        }
    }

    @TempDir
    Path folder;

    private final FakeStore store = new FakeStore();
    private final LogQueue queue = new LogQueue(10);
    private LocalStore local;
    private LogWriter writer;

    @BeforeEach
    void setUp() {
        this.local = new LocalStore(new SqlSettingsStore("org.sqlite.JDBC", "jdbc:sqlite:" + this.folder.resolve("local.db"), null, null), "MCLibs");
        this.writer = writer();
    }

    private LogWriter writer() {
        return new LogWriter(this.queue, this.store, this.local, 3, Logger.getAnonymousLogger());
    }

    private void add(String type, LogCategory category) {
        this.queue.add(new LogEntry(UUID.randomUUID(), "Shop", "1", type, category, LogSeverity.INFO, "test", 1, new UUID(0, 1),
                new UUID(0, 2), null, LogActor.SERVER, null, Map.of("a", "b")));
    }

    @Test
    void entriesWaitOnTheDiskWhileTheDatabaseIsAwayAlsoOverARestart() {
        this.store.away = true;
        add("one", LogCategory.ACTIVITY);
        this.writer.flush();
        add("two", LogCategory.ACTIVITY);
        this.writer.finish();
        assertEquals(2, this.writer.health().onDisk());
        assertNotNull(this.writer.health().lastError());

        this.store.away = false;
        LogWriter next = writer();
        add("three", LogCategory.ACTIVITY);
        next.flush();
        assertEquals(List.of("one", "two", "three"), this.store.types());
        assertEquals(0, next.health().onDisk());
        assertNull(next.health().lastError());
        assertTrue(this.local.read().isEmpty());
    }

    @Test
    void aFullDiskKeepsEntriesInMemoryAndAFullMemoryKeepsWhatMatters() {
        this.store.away = true;
        for (int i = 0; i < 4; i++) {
            add("early", LogCategory.ACTIVITY);
            this.writer.flush();
        }
        for (int i = 0; i < 12; i++) {
            add("late", LogCategory.ACTIVITY);
        }
        add("changed", LogCategory.AUDIT);
        this.writer.flush();
        assertEquals(3, this.writer.health().onDisk());
        assertEquals(11, this.writer.health().inMemory());
        assertEquals(Map.of("late", 3), this.queue.takeDropped());

        this.store.away = false;
        this.writer.flush();
        assertEquals(14, this.store.stored.size());
        assertTrue(this.store.types().contains("changed"));
    }

    @Test
    void aBatchTheDatabaseRefusesDoesNotBlockTheOthers() {
        this.store.refuses = true;
        add("bad", LogCategory.ACTIVITY);
        this.writer.flush();
        this.store.refuses = false;
        add("good", LogCategory.ACTIVITY);
        this.writer.flush();
        assertEquals(List.of("good"), this.store.types());
        assertEquals(1, this.writer.health().refused());
        assertEquals(0, this.writer.health().onDisk());
        assertEquals(1, this.local.read().size(), "a person can look at it");
    }

    @Test
    void theQueueKnowsTheTypesOfEachPlugin() {
        add("one", LogCategory.ACTIVITY);
        assertEquals(List.of("one"), this.queue.types("Shop"));
        assertEquals(List.of("one"), this.queue.types(null));
        assertEquals(List.of(), this.queue.types("Other"));
    }
}
