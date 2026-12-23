package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpResult;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the retry loop against scripted answers.
 */
class DiscordDeliveryTest {

    /**
     * The answers still to give.
     */
    private final Deque<CompletableFuture<HttpResult>> answers = new ArrayDeque<>();

    /**
     * How many requests arrived.
     */
    private int requests;

    private void answer(int status, String body, Map<String, List<String>> headers) {
        this.answers.add(CompletableFuture.completedFuture(
                new HttpResult(status, headers, body.getBytes(StandardCharsets.UTF_8), null)));
    }

    private DiscordDelivery delivery(Duration total) {
        DiscordConfig config = new DiscordConfig(URI.create("https://discord.test"), Duration.ofSeconds(1),
                Duration.ofSeconds(1), 4, 3, Duration.ofMillis(5), total);
        return new DiscordDelivery(new DiscordRequests(config.baseUri(), new DiscordCredential.Webhook("1", "fake")),
                config, call -> {
                    this.requests++;
                    return this.answers.remove();
                }, Logger.getAnonymousLogger());
    }

    private static DiscordSendResult deliver(DiscordDelivery delivery) {
        return assertTimeoutPreemptively(Duration.ofSeconds(5), () -> delivery.deliver(DiscordMessage.of("hello")));
    }

    @Test
    void sendsTheFirstMessageAtOnce() {
        answer(204, "", Map.of());

        assertEquals(DiscordSendResult.sent(204), deliver(delivery(Duration.ofSeconds(5))));
    }

    @Test
    void retriesAfterAServerErrorAndALostConnection() {
        answer(503, "", Map.of());
        this.answers.add(CompletableFuture.failedFuture(new IOException("reset")));
        answer(204, "", Map.of());

        assertTrue(deliver(delivery(Duration.ofSeconds(5))).isSent());
        assertEquals(3, this.requests);
    }

    @Test
    void stopsAfterTheLastAttempt() {
        for (int i = 0; i < 3; i++) {
            answer(429, "", Map.of());
        }

        assertEquals(DiscordSendResult.failed(429, "HTTP 429"), deliver(delivery(Duration.ofSeconds(5))));
        assertEquals(3, this.requests);
    }

    @Test
    void doesNotRetryABadCredential() {
        answer(401, "", Map.of());

        assertEquals(401, deliver(delivery(Duration.ofSeconds(5))).httpStatus());
        assertEquals(1, this.requests);
    }

    @Test
    void waitsAsLongAsDiscordSays() {
        answer(429, "{\"retry_after\":0.2}", Map.of());
        answer(204, "", Map.of());
        long start = System.nanoTime();

        assertTrue(deliver(delivery(Duration.ofSeconds(5))).isSent());
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toMillis() >= 190);
    }

    @Test
    void givesUpWhenTheStatedWaitIsTooLong() {
        answer(429, "{\"retry_after\":3600}", Map.of());
        DiscordDelivery delivery = delivery(Duration.ofSeconds(1));

        assertEquals(429, deliver(delivery).httpStatus());
        assertEquals(DiscordSendResult.Status.FAILED, deliver(delivery).status());
        assertEquals(1, this.requests);
    }
}
