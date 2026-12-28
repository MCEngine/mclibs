package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogEntry;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** The log of one plugin. Recording only puts an entry in a queue, so it is safe on a game thread. */
public final class PluginLog {

    private final LogOrigin origin;
    private final LongSupplier clock;
    private final Consumer<LogEntry> sink;
    private final OperationStats stats = new OperationStats();

    /**
     * @param origin Where the entries come from.
     * @param clock  The time in milliseconds since 1970.
     * @param sink   Takes the entries. It must not wait.
     */
    public PluginLog(LogOrigin origin, LongSupplier clock, Consumer<LogEntry> sink) {
        this.origin = origin;
        this.clock = clock;
        this.sink = sink;
    }

    /**
     * Makes a log that hands every entry to a function, for the tests of a plugin.
     *
     * @param sink Takes the entries.
     * @return The log.
     */
    public static PluginLog to(Consumer<LogEntry> sink) {
        return new PluginLog(new LogOrigin("Test", "0", new UUID(0, 1), new UUID(0, 2)), System::currentTimeMillis, sink);
    }

    /**
     * Records an entry. Who did it comes from {@link LogContext}.
     *
     * @param draft The entry.
     */
    public void record(LogDraft draft) {
        long now = this.clock.getAsLong();
        draft.all().forEach(entry -> this.sink.accept(entry.finish(this.origin, now)));
    }

    /**
     * Watches a storage: every change goes to the audit log, and failed and slow calls to the event log.
     *
     * @param type    The interface of the storage.
     * @param storage The storage.
     * @param changes Says what a call changed.
     * @param <T>     The interface of the storage.
     * @return A storage that does the same and is watched. Give this one to the plugin.
     */
    public <T> T observe(Class<T> type, T storage, ChangeDescriber changes) {
        return type.cast(StorageObserver.of(type, storage, this, changes));
    }

    long now() {
        return this.clock.getAsLong();
    }

    OperationStats stats() {
        return this.stats;
    }

    /** {@return how the storage did since the last call of this, empty when nobody used it} */
    public Map<String, String> drainStorageStats() {
        return this.stats.drain();
    }
}
