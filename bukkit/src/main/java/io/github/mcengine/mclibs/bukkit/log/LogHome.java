package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.common.log.LogHealth;
import io.github.mcengine.mclibs.common.log.LogQueue;
import io.github.mcengine.mclibs.common.log.LogStore;
import io.github.mcengine.mclibs.common.log.LogWriter;
import io.github.mcengine.mclibs.common.settings.LocalStore;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** What records the log while the server runs: the queue, the store, and the one thread between them. */
final class LogHome {

    private static final String SERVER_ID = "log.server_id";
    private static final long HOUR_SECONDS = 3600;
    private static final long CLOSE_SECONDS = 15;

    private static volatile LogHome current;

    private final LogSettings settings;
    private final LogStore store;
    private final LogQueue queue;
    private final LogWriter writer;
    private final UUID serverId;
    private final UUID instanceId = UUID.randomUUID();
    private final Logger logger;
    private final ScheduledExecutorService thread = Executors.newSingleThreadScheduledExecutor(work -> {
        Thread thread = new Thread(work, "MCLibs-Log");
        thread.setDaemon(true);
        return thread;
    });

    LogHome(LogSettings settings, LogStore store, LocalStore local, Logger logger) {
        this.settings = settings;
        this.store = store;
        this.queue = new LogQueue(settings.memoryEntries());
        this.writer = new LogWriter(this.queue, store, local, settings.diskEntries(), logger);
        this.serverId = serverId(local);
        this.logger = logger;
    }

    /** {@return what records now, or null when nothing does} */
    static LogHome current() {
        return current;
    }

    static void use(LogHome home) {
        current = home;
    }

    /** Never copied to another server, because the local database of MCLibs is not. */
    private static UUID serverId(LocalStore local) {
        String known = local.read().get(SERVER_ID);
        if (known != null) {
            return UUID.fromString(known);
        }
        UUID fresh = UUID.randomUUID();
        local.write(SERVER_ID, fresh.toString());
        return fresh;
    }

    /**
     * Starts to store.
     *
     * @param hourly Records a summary of the last hour.
     */
    void start(Runnable hourly) {
        this.thread.scheduleWithFixedDelay(guarded(this.writer::flush), this.settings.flushSeconds(), this.settings.flushSeconds(),
                TimeUnit.SECONDS);
        this.thread.scheduleWithFixedDelay(guarded(hourly), HOUR_SECONDS, HOUR_SECONDS, TimeUnit.SECONDS);
        this.thread.scheduleWithFixedDelay(guarded(this::prune), 60, HOUR_SECONDS, TimeUnit.SECONDS);
    }

    /** A timer that throws once never runs again. */
    private Runnable guarded(Runnable work) {
        return () -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                this.logger.log(Level.WARNING, "The log of the plugins had a problem", e);
            }
        };
    }

    private void prune() {
        for (boolean audit : new boolean[] {false, true}) {
            int days = this.settings.keepDays(audit);
            if (days > 0) {
                long before = System.currentTimeMillis() - Duration.ofDays(days).toMillis();
                while (this.store.prune(audit, before) >= LogStore.MAX_PRUNE) {
                    this.writer.flush();
                }
            }
        }
    }

    void close() {
        this.thread.execute(guarded(this.writer::finish));
        this.thread.shutdown();
        try {
            if (!this.thread.awaitTermination(CLOSE_SECONDS, TimeUnit.SECONDS)) {
                this.logger.severe("The database did not answer, so the last entries of the log are lost.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        this.store.close();
    }

    LogStore store() {
        return this.store;
    }

    LogQueue queue() {
        return this.queue;
    }

    UUID serverId() {
        return this.serverId;
    }

    UUID instanceId() {
        return this.instanceId;
    }

    LogHealth health() {
        return this.writer.health();
    }
}
