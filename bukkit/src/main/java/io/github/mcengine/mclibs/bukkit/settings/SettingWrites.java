package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.log.LogContext;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Saves changes off the game threads, one after the other, so the last change of a setting wins. */
final class SettingWrites {

    private static final long CLOSE_SECONDS = 10;

    /** The end of the queue. It never fails. */
    private static CompletableFuture<Void> last = CompletableFuture.completedFuture(null);

    private SettingWrites() {
    }

    static synchronized CompletableFuture<Void> add(Runnable write) {
        CompletableFuture<Void> done = last.thenRunAsync(LogContext.keep(write));
        last = done.exceptionally(error -> null);
        return done;
    }

    /** Waits for what is not saved yet. */
    static void finish() throws TimeoutException {
        CompletableFuture<Void> end;
        synchronized (SettingWrites.class) {
            end = last;
        }
        try {
            end.get(CLOSE_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }
}
