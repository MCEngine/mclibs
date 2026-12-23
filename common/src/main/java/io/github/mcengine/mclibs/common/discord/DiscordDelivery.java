package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.logging.Logger;

/**
 * Delivers one message at a time, waiting out rate limits and retrying.
 *
 * <p>Every method blocks and belongs to the one sending thread. A sender posts
 * to one channel, so one {@code readyAt} covers its rate limit bucket and
 * Discord's global limit alike.</p>
 */
final class DiscordDelivery {

    /**
     * Builds the requests.
     */
    private final DiscordRequests requests;

    /**
     * Decides about retries.
     */
    private final DiscordRetryPolicy retries;

    /**
     * How long one message may take, waits included.
     */
    private final Duration maxTotalTime;

    /**
     * Sends the requests.
     */
    private final HttpTransport transport;

    /**
     * Where undelivered messages are reported.
     */
    private final Logger logger;

    /**
     * When Discord accepts the next request.
     */
    private Instant readyAt = Instant.EPOCH;

    /**
     * Builds the delivery.
     *
     * @param requests  builds the requests
     * @param config    the retry limits
     * @param transport sends the requests
     * @param logger    where undelivered messages are reported
     */
    DiscordDelivery(DiscordRequests requests, DiscordConfig config, HttpTransport transport, Logger logger) {
        this.requests = requests;
        this.retries = new DiscordRetryPolicy(config.initialBackoff(), config.maxAttempts());
        this.maxTotalTime = config.maxTotalRetryTime();
        this.transport = transport;
        this.logger = logger;
    }

    /**
     * Delivers one message.
     *
     * @param message the message
     * @return what became of it
     */
    DiscordSendResult deliver(DiscordMessage message) {
        try {
            DiscordSendResult result = attempt(this.requests.post(message), Instant.now().plus(this.maxTotalTime));
            if (!result.isSent()) {
                this.logger.warning("Discord message was not delivered: " + result.detail());
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return DiscordSendResult.dropped("the sender was closed");
        }
    }

    /**
     * Attempts a request until it is accepted, refused for good or out of time.
     *
     * @param call     the request
     * @param deadline when to give up
     * @return the outcome
     * @throws InterruptedException if the sender is closed meanwhile
     */
    private DiscordSendResult attempt(HttpCall call, Instant deadline) throws InterruptedException {
        int status = 0;
        String problem = "rate limited for too long";
        for (int attempt = 1; !this.readyAt.isAfter(deadline); attempt++) {
            waitUntilReady();
            Optional<Duration> stated = Optional.empty();
            try {
                HttpResult answer = this.transport.send(call).get();
                status = answer.status();
                problem = "HTTP " + status;
                stated = DiscordRetryPolicy.statedWait(answer);
                stated.ifPresent(this::hold);
                if (answer.isSuccess()) {
                    return DiscordSendResult.sent(status);
                }
            } catch (ExecutionException e) {
                // Only the class name: a message could quote the address, which holds the webhook token.
                status = 0;
                problem = e.getCause().getClass().getSimpleName();
            }
            if (!this.retries.isRetryable(status) || !this.retries.hasAttemptsLeft(attempt)) {
                break;
            }
            if (stated.isEmpty()) {
                hold(this.retries.backoffFor(attempt));
            }
        }
        return DiscordSendResult.failed(status, problem);
    }

    /**
     * Holds back the next request.
     *
     * @param wait how long
     */
    private void hold(Duration wait) {
        this.readyAt = Instant.now().plus(wait);
    }

    private void waitUntilReady() throws InterruptedException {
        Duration wait = Duration.between(Instant.now(), this.readyAt);
        if (wait.isPositive()) {
            Thread.sleep(wait);
        }
    }
}
