package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Stands in front of the storage of a plugin and records what goes through. */
final class StorageObserver implements InvocationHandler {

    private static final long REPEAT_MILLIS = 60_000;
    private static final long SLOW_NANOS = 1_000_000_000L;
    private static final String SOURCE = "storage";
    /** They neither change data nor say how fast the storage is. */
    private static final Set<String> UNSEEN = Set.of("close", "shutdown", "initialize", "initializeSchema", "open");
    private static final Object[] NOTHING = {};

    private final Object storage;
    private final PluginLog log;
    private final ChangeDescriber changes;
    private final RepeatGuard repeats;

    private StorageObserver(Object storage, PluginLog log, ChangeDescriber changes) {
        this.storage = storage;
        this.log = log;
        this.changes = changes;
        this.repeats = new RepeatGuard(REPEAT_MILLIS, log::now);
    }

    static Object of(Class<?> type, Object storage, PluginLog log, ChangeDescriber changes) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, new StorageObserver(storage, log, changes));
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] given) throws Throwable {
        Object[] arguments = given == null ? NOTHING : given;
        if (method.getDeclaringClass() == Object.class || arguments.length == 0 && UNSEEN.contains(method.getName())) {
            return run(method, given);
        }
        long start = System.nanoTime();
        Object answer;
        try {
            answer = run(method, given);
        } catch (Exception e) {
            ended(method.getName(), arguments, null, e, start);
            throw e;
        }
        if (answer instanceof CompletableFuture<?> future) {
            return later(future, method.getName(), arguments, start);
        }
        ended(method.getName(), arguments, answer, null, start);
        return answer;
    }

    private Object run(Method method, Object[] arguments) throws Throwable {
        try {
            return method.invoke(this.storage, arguments);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private <T> CompletableFuture<T> later(CompletableFuture<T> future, String method, Object[] arguments, long start) {
        LogContext context = LogContext.current();
        CompletableFuture<T> observed = new CompletableFuture<>();
        future.whenComplete((answer, error) -> context.run(() -> {
            ended(method, arguments, answer, error, start);
            // What waits for the answer runs in here, so it keeps the context.
            if (error == null) {
                observed.complete(answer);
            } else {
                observed.completeExceptionally(error);
            }
        }));
        return observed;
    }

    /** Whatever goes wrong while recording must not reach the plugin. */
    private void ended(String method, Object[] arguments, Object answer, Throwable error, long start) {
        long took = System.nanoTime() - start;
        this.log.stats().add(took, error != null);
        try {
            LogDraft change = this.changes.describe(method, arguments, answer);
            if (change != null) {
                change.all().forEach(entry -> sign(entry.source(SOURCE), error));
                this.log.record(change);
            }
            if (error != null && !isRefusal(cause(error))) {
                this.repeats.pass(method + cause(error).getClass()).ifPresent(times -> this.log.record(LogDraft.integrity("storage.failed")
                        .source(SOURCE).with("operation", method).with("error", cause(error).getClass().getSimpleName())
                        .with("repeated", times == 0 ? null : times)));
            } else if (took >= SLOW_NANOS) {
                this.repeats.pass("slow " + method).ifPresent(times -> this.log.record(LogDraft.operation("storage.slow")
                        .source(SOURCE).severity(LogSeverity.WARNING).with("operation", method).with("ms", took / 1_000_000)
                        .with("repeated", times == 0 ? null : times)));
            }
        } catch (RuntimeException e) {
            this.repeats.pass("describe " + method).ifPresent(times -> this.log.record(LogDraft.operation("log.failed")
                    .source(SOURCE).severity(LogSeverity.WARNING).with("operation", method).with("error", e.getClass().getSimpleName())));
        }
    }

    private static void sign(LogDraft change, Throwable error) {
        if (error == null) {
            change.withDefault("result", "done");
            return;
        }
        Throwable cause = cause(error);
        // Only the text of a refusal is for people. That of a broken database may name its address.
        change.severity(LogSeverity.WARNING).with("result", "failed")
                .with("reason", isRefusal(cause) ? cause.getMessage() : cause.getClass().getSimpleName());
    }

    private static boolean isRefusal(Throwable cause) {
        return cause.getClass() == IllegalStateException.class || cause.getClass() == IllegalArgumentException.class;
    }

    private static Throwable cause(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }
}
