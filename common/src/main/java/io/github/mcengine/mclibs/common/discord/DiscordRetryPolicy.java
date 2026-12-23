package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.json.Json;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Decides which failures are worth another attempt and how long to wait first.
 *
 * <p>Rate limits and server errors are retried. Every other refusal describes a
 * broken request or credential and would fail the same way again. A wait Discord
 * states always wins over the computed one: ignoring it gets a client banned.</p>
 */
final class DiscordRetryPolicy {

    /**
     * The status Discord sends when a rate limit is reached.
     */
    private static final int TOO_MANY_REQUESTS = 429;

    /**
     * The delay before the first retry.
     */
    private final Duration initialBackoff;

    /**
     * How many times one message is attempted, the first included.
     */
    private final int maxAttempts;

    /**
     * Creates a policy.
     *
     * @param initialBackoff the delay before the first retry
     * @param maxAttempts    how many attempts one message gets in total
     */
    DiscordRetryPolicy(Duration initialBackoff, int maxAttempts) {
        this.initialBackoff = initialBackoff;
        this.maxAttempts = maxAttempts;
    }

    /**
     * Reports whether a status is worth another attempt.
     *
     * @param status the HTTP status; 0 when no answer arrived
     * @return true if another attempt could succeed
     */
    boolean isRetryable(int status) {
        return status == 0 || status == TOO_MANY_REQUESTS || status >= 500;
    }

    /**
     * Reports whether another attempt remains.
     *
     * @param attempt the number of attempts made, starting at one
     * @return true while attempts are left
     */
    boolean hasAttemptsLeft(int attempt) {
        return attempt < this.maxAttempts;
    }

    /**
     * Computes the wait before the next attempt: doubled each time, with up to a
     * quarter added at random.
     *
     * @param attempt the number of attempts made, starting at one
     * @return the wait
     */
    Duration backoffFor(int attempt) {
        long base = this.initialBackoff.toMillis() * (1L << Math.min(attempt - 1, 16));
        return Duration.ofMillis(base + ThreadLocalRandom.current().nextLong(base / 4 + 1));
    }

    /**
     * Reads the wait Discord states in an answer: {@code retry_after} of a 429,
     * or the reset time of a bucket this request used up.
     *
     * @param result the answer
     * @return the wait, or empty when none is stated
     */
    static Optional<Duration> statedWait(HttpResult result) {
        if (result.status() == TOO_MANY_REQUESTS) {
            return seconds(retryAfter(result.text())).or(() -> seconds(result.header("retry-after").orElse("")));
        }
        return "0".equals(result.header("x-ratelimit-remaining").orElse(""))
                ? seconds(result.header("x-ratelimit-reset-after").orElse(""))
                : Optional.empty();
    }

    /**
     * Reads {@code retry_after} from a 429 body.
     *
     * @param body the body; a proxy in front of Discord may answer with HTML
     * @return the seconds as text; empty when absent
     */
    private static String retryAfter(String body) {
        try {
            return Json.parse(body).get("retry_after").text();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    /**
     * Parses a number of seconds.
     *
     * @param text the number, which may have decimals
     * @return the duration, or empty when it is not a number
     */
    private static Optional<Duration> seconds(String text) {
        try {
            return Optional.of(Duration.ofMillis(Math.max(0, (long) Math.ceil(Double.parseDouble(text) * 1000))));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
