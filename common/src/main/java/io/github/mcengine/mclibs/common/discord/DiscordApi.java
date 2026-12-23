package io.github.mcengine.mclibs.common.discord;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

/**
 * Sends messages to one Discord channel.
 *
 * <p>No method waits for the network: {@link #send(DiscordMessage)} queues the
 * message and returns, so it is safe on the server thread. The future completes
 * on the sending thread. Implementations are thread-safe, own one daemon thread
 * and must be {@linkplain #close() closed} when the plugin is disabled.</p>
 */
public interface DiscordApi extends AutoCloseable {

    /**
     * Creates a sender with the default settings.
     *
     * @param credential the webhook, or the bot and its channel, to post with
     * @param logger     where dropped and undelivered messages are reported,
     *                   never with the message or the credential
     * @return a new sender the caller must close
     */
    static DiscordApi create(DiscordCredential credential, Logger logger) {
        return create(credential, DiscordConfig.defaults(), logger);
    }

    /**
     * Creates a sender.
     *
     * @param credential the webhook, or the bot and its channel, to post with
     * @param config     timeouts, queue size and retry limits
     * @param logger     where dropped and undelivered messages are reported,
     *                   never with the message or the credential
     * @return a new sender the caller must close
     */
    static DiscordApi create(DiscordCredential credential, DiscordConfig config, Logger logger) {
        return QueuedDiscordApi.open(credential, config, logger);
    }

    /**
     * Queues a message.
     *
     * <p>When the queue is full, the oldest waiting message makes room and its
     * future completes as {@link DiscordSendResult.Status#DROPPED}. The future
     * never fails: it always completes with a result.</p>
     *
     * @param message the message to deliver
     * @return a future completing with the outcome
     * @throws IllegalStateException if this sender has been closed
     */
    CompletableFuture<DiscordSendResult> send(DiscordMessage message);

    /**
     * Queues a plain text message that mentions nobody.
     *
     * @param content the text
     * @return a future completing with the outcome
     * @throws IllegalArgumentException if the text is blank or longer than
     *                                  {@link DiscordMessage#MAX_CONTENT_LENGTH}
     * @throws IllegalStateException    if this sender has been closed
     */
    default CompletableFuture<DiscordSendResult> sendMessage(String content) {
        return send(DiscordMessage.of(content));
    }

    /**
     * Counts the messages discarded because the queue was full.
     *
     * @return the count since this sender was created
     */
    long droppedCount();

    /**
     * Stops sending. Messages still waiting complete as
     * {@link DiscordSendResult.Status#DROPPED}. A second call does nothing.
     */
    @Override
    void close();
}
