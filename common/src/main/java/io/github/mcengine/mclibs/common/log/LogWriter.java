package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/** Moves entries from the queue to the store, over the disk while the store is away. It waits, so it needs a thread of its own. */
public final class LogWriter {

    private static final long WARN_MILLIS = 600_000;

    private final LogQueue queue;
    private final LogStore store;
    private final LogSpool spool;
    private final Logger logger;
    private boolean away;
    private long warnedAt;
    private volatile int spooled;
    private volatile long stored;
    private volatile long refused;
    private volatile long storedAt;
    private volatile String lastError;

    /**
     * @param queue       What to store.
     * @param store       Where.
     * @param local       The disk of this server.
     * @param diskEntries The most entries that wait on the disk.
     * @param logger      Tells the owner when it does not work.
     */
    public LogWriter(LogQueue queue, LogStore store, LocalStore local, int diskEntries, Logger logger) {
        this.queue = queue;
        this.store = store;
        this.spool = new LogSpool(local, diskEntries);
        this.logger = logger;
        this.spooled = this.spool.entries();
    }

    /** Stores what waits, the oldest first. */
    public void flush() {
        write(true);
    }

    /** Stores what waits before the server stops. A store that did not answer the last time is not asked again. */
    public void finish() {
        write(!this.away);
        if (this.queue.size() > 0) {
            this.logger.severe(this.queue.size() + " entries of the log are lost, because neither the database nor the disk took them.");
        }
    }

    private void write(boolean ask) {
        try {
            this.away = !ask || !sendWaiting();
            // Without room on the disk the entries stay in memory, until that is full too.
            while (!this.away || this.spool.hasRoom()) {
                List<LogEntry> batch = this.queue.take();
                if (batch.isEmpty()) {
                    break;
                }
                if (this.away || !send(batch)) {
                    this.away = true;
                    keep(batch);
                }
            }
        } catch (SettingsStoreException e) {
            // The disk of this server.
            failed(e);
        }
        this.spooled = this.spool.entries();
    }

    /** {@return whether the store took, or refused for good, all that waited on the disk} */
    private boolean sendWaiting() {
        Optional<LogSpool.Kept> oldest = this.spool.oldest();
        if (oldest.isEmpty()) {
            return true;
        }
        // One first, so a store that is still away does not cost a read of the whole disk.
        if (!send(oldest.get().entries())) {
            return false;
        }
        this.spool.remove(oldest.get());
        for (LogSpool.Kept kept : this.spool.all()) {
            if (!send(kept.entries())) {
                return false;
            }
            this.spool.remove(kept);
        }
        return true;
    }

    /** {@return false when the store is away; a batch it refuses for good is put aside and counts as done} */
    private boolean send(List<LogEntry> batch) {
        try {
            this.store.record(batch);
            this.stored += batch.size();
            this.storedAt = System.currentTimeMillis();
            this.lastError = null;
            return true;
        } catch (LogRefusedException e) {
            this.lastError = ErrorText.of(e);
            this.refused += batch.size();
            this.logger.warning("The database does not accept " + batch.size() + " entries of the log: " + e.getMessage()
                    + (this.spool.putAside(batch) ? ". They stay in the local database of MCLibs." : ". There is no room to keep them."));
            return true;
        } catch (RuntimeException e) {
            failed(e);
            return false;
        }
    }

    private void keep(List<LogEntry> batch) {
        try {
            this.spool.keep(batch);
        } catch (SettingsStoreException e) {
            this.queue.drop(batch);
            throw e;
        }
    }

    private void failed(RuntimeException error) {
        this.lastError = ErrorText.of(error);
        long now = System.currentTimeMillis();
        if (now - this.warnedAt >= WARN_MILLIS) {
            this.warnedAt = now;
            this.logger.warning("Could not store the log of the plugins; it waits on the disk and is sent again: " + this.lastError);
        }
    }

    /** {@return how recording goes} */
    public LogHealth health() {
        return new LogHealth(this.queue.recorded(), this.stored, this.queue.size(), this.spooled, this.queue.dropped(), this.refused,
                this.storedAt, this.lastError);
    }
}
