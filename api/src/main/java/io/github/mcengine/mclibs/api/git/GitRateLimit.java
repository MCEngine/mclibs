package io.github.mcengine.mclibs.api.git;

import java.time.Instant;

/**
 * How many requests a host still accepts.
 *
 * @param limit     The requests allowed per window; -1 when the host does not say.
 * @param remaining The requests left in this window; -1 when the host does not say.
 * @param reset     When the window starts again; null when the host does not say.
 */
public record GitRateLimit(long limit, long remaining, Instant reset) {

    /**
     * Builds the limit from the reset time hosts send.
     *
     * @param limit        The requests allowed per window; -1 when unknown.
     * @param remaining    The requests left; -1 when unknown.
     * @param resetSeconds The reset time in seconds since 1970; -1 when unknown.
     * @return The limit.
     */
    public static GitRateLimit of(long limit, long remaining, long resetSeconds) {
        return new GitRateLimit(limit, remaining, resetSeconds < 0 ? null : Instant.ofEpochSecond(resetSeconds));
    }
}
