package io.github.mcengine.mclibs.common.http;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Ends a request that takes too long. The timeout of a JDK request stops
 * counting when the headers arrive, so an answer that stalls in its body would
 * otherwise never end.
 */
public final class HttpDeadline {

    private HttpDeadline() {
    }

    /**
     * Limits a running request.
     *
     * @param request What the JDK client answered for the request.
     * @param limit   How long the whole answer may take from now.
     * @param <T>     The answer.
     * @return A future that fails with a {@link java.util.concurrent.TimeoutException} at the limit, which also
     *         cancels the request.
     */
    public static <T> CompletableFuture<T> within(CompletableFuture<T> request, Duration limit) {
        return request.copy().orTimeout(limit.toMillis(), TimeUnit.MILLISECONDS)
                .whenComplete((answer, error) -> request.cancel(true));
    }
}
