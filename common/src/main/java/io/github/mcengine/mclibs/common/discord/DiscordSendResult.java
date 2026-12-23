package io.github.mcengine.mclibs.common.discord;

import java.util.Objects;

/**
 * The outcome of one attempt to deliver a message to Discord.
 *
 * <p>A send never throws at the caller; it completes with one of these instead,
 * so a Discord outage degrades quietly rather than propagating into game code.
 *
 * @param status     what happened
 * @param httpStatus the HTTP status Discord returned, or {@code 0} when no
 *                   response was received
 * @param detail     a short, credential-free explanation suitable for a log line
 */
public record DiscordSendResult(Status status, int httpStatus, String detail) {

    /**
     * The three ways a send can end.
     */
    public enum Status {

        /** Discord accepted the message. */
        SENT,

        /** The queue was full, so the message was discarded without being sent. */
        DROPPED,

        /** The message was attempted and could not be delivered. */
        FAILED
    }

    /**
     * Validates the components.
     *
     * @throws NullPointerException if {@code status} or {@code detail} is
     *                              {@code null}
     */
    public DiscordSendResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(detail, "detail");
    }

    /**
     * Creates a successful result.
     *
     * @param httpStatus the 2xx status Discord returned
     * @return a result whose status is {@link Status#SENT}
     */
    public static DiscordSendResult sent(int httpStatus) {
        return new DiscordSendResult(Status.SENT, httpStatus, "sent");
    }

    /**
     * Creates a result for a message discarded by backpressure.
     *
     * @param detail why the message was dropped
     * @return a result whose status is {@link Status#DROPPED}
     * @throws NullPointerException if {@code detail} is {@code null}
     */
    public static DiscordSendResult dropped(String detail) {
        return new DiscordSendResult(Status.DROPPED, 0, detail);
    }

    /**
     * Creates a result for a message that was attempted and failed.
     *
     * @param httpStatus the status Discord returned, or {@code 0} if the request
     *                   never completed
     * @param detail     a short, credential-free explanation
     * @return a result whose status is {@link Status#FAILED}
     * @throws NullPointerException if {@code detail} is {@code null}
     */
    public static DiscordSendResult failed(int httpStatus, String detail) {
        return new DiscordSendResult(Status.FAILED, httpStatus, detail);
    }

    /**
     * Reports whether Discord accepted the message.
     *
     * @return {@code true} when {@link #status()} is {@link Status#SENT}
     */
    public boolean isSent() {
        return status == Status.SENT;
    }
}
