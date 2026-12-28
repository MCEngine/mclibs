package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogActor;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Who the current thread works for, so that code deep inside a plugin does not have to be told.
 *
 * @param actor         Who.
 * @param correlationId Shared by everything that belongs to one command or one tool call, or null.
 */
public record LogContext(LogActor actor, UUID correlationId) {

    private static final LogContext NOBODY = new LogContext(LogActor.SERVER, null);
    private static final ThreadLocal<LogContext> CURRENT = ThreadLocal.withInitial(() -> NOBODY);

    /**
     * @param actor Who starts something.
     * @return A context with a correlation id of its own.
     */
    public static LogContext start(LogActor actor) {
        return new LogContext(actor, UUID.randomUUID());
    }

    /** {@return the context of this thread, the server when nobody else is known} */
    public static LogContext current() {
        return CURRENT.get();
    }

    /**
     * Makes this the context of the thread until someone else changes it. Prefer {@link #call}, which puts the old one back.
     *
     * @return The context before.
     */
    public LogContext enter() {
        LogContext before = CURRENT.get();
        CURRENT.set(this);
        return before;
    }

    /**
     * Runs work in this context.
     *
     * @param work The work.
     */
    public void run(Runnable work) {
        call(() -> {
            work.run();
            return null;
        });
    }

    /**
     * Runs work in this context.
     *
     * @param work The work.
     * @param <T>  What it answers.
     * @return Its answer.
     */
    public <T> T call(Supplier<T> work) {
        LogContext before = enter();
        try {
            return work.get();
        } finally {
            before.enter();
        }
    }

    /**
     * Takes the context of this thread along to another thread. The scheduler of MCLibs does it on its own.
     *
     * @param work What another thread runs later; may be null.
     * @return The same work, in the context of now.
     */
    public static Runnable keep(Runnable work) {
        LogContext now = current();
        return work == null || now == NOBODY ? work : () -> now.run(work);
    }

    /**
     * Does work on another thread, in the context of this one.
     *
     * @param work The work.
     * @param <T>  What it answers.
     * @return A future holding its answer.
     */
    public static <T> CompletableFuture<T> async(Supplier<T> work) {
        LogContext now = current();
        return CompletableFuture.supplyAsync(() -> now.call(work));
    }
}
