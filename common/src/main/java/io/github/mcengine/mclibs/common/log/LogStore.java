package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;

import java.util.List;

/**
 * Where the entries of every plugin are kept. Its methods wait for the database, so call them off the game threads.
 * They throw {@link SettingsStoreException} when the database cannot be reached.
 */
public interface LogStore extends AutoCloseable {

    /** The most entries that are recorded together. */
    int MAX_BATCH = 1000;
    /** The most entries that one call of {@link #prune} deletes, or a few more that happened in the same millisecond. */
    int MAX_PRUNE = 5000;

    /**
     * Stores entries. One that is there already changes nothing.
     *
     * @param entries 1 to {@value #MAX_BATCH} entries of one run of one server.
     * @throws LogRefusedException When the database will never take these entries.
     */
    void record(List<LogEntry> entries);

    /**
     * @param query Which entries.
     * @return The entries, the newest first.
     */
    List<LogEntry> find(LogQuery query);

    /**
     * Deletes the oldest entries, at most about {@value #MAX_PRUNE}.
     *
     * @param audit  Whether of the audit log.
     * @param before Only entries older than this.
     * @return How many it deleted.
     */
    int prune(boolean audit, long before);

    /** Closes what is open. */
    @Override
    default void close() {
        // Most stores keep nothing open.
    }
}
