package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks which failures are retried and how long the wait is.
 */
class DiscordRetryPolicyTest {

    private final DiscordRetryPolicy policy = new DiscordRetryPolicy(Duration.ofMillis(100), 3);

    private static Optional<Duration> wait(int status, String body, Map<String, List<String>> headers) {
        return DiscordRetryPolicy.statedWait(new HttpResult(status, headers, body.getBytes(StandardCharsets.UTF_8), null));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 429, 500, 502, 503, 504})
    void retriesWhatMayPass(int status) {
        assertTrue(this.policy.isRetryable(status));
    }

    @ParameterizedTest
    @ValueSource(ints = {302, 400, 401, 403, 404, 413})
    void doesNotRetryWhatFailsAgain(int status) {
        assertFalse(this.policy.isRetryable(status));
    }

    @Test
    void countsTheFirstAttempt() {
        assertTrue(this.policy.hasAttemptsLeft(2));
        assertFalse(this.policy.hasAttemptsLeft(3));
    }

    @Test
    void doublesTheBackoffWithinTheJitter() {
        for (int attempt = 1; attempt <= 3; attempt++) {
            long base = 100L << (attempt - 1);
            long millis = this.policy.backoffFor(attempt).toMillis();
            assertTrue(millis >= base && millis <= base * 5 / 4, attempt + ": " + millis);
        }
    }

    @Test
    void readsTheWaitOfARateLimit() {
        assertEquals(Optional.of(Duration.ofMillis(1750)), wait(429, "{\"retry_after\":1.75,\"global\":false}", Map.of()));
        assertEquals(Optional.of(Duration.ofSeconds(3)), wait(429, "<html>", Map.of("retry-after", List.of("3"))));
        assertEquals(Optional.empty(), wait(429, "{\"retry_after\":\"soon\"}", Map.of()));
        assertEquals(Optional.empty(), wait(429, "", Map.of()));
    }

    @Test
    void readsTheResetOfAUsedUpBucket() {
        List<String> reset = List.of("0.5");
        assertEquals(Optional.of(Duration.ofMillis(500)),
                wait(204, "", Map.of("x-ratelimit-remaining", List.of("0"), "x-ratelimit-reset-after", reset)));
        assertEquals(Optional.empty(),
                wait(204, "", Map.of("x-ratelimit-remaining", List.of("4"), "x-ratelimit-reset-after", reset)));
    }
}
