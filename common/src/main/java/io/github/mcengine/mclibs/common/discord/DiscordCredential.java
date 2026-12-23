package io.github.mcengine.mclibs.common.discord;

import java.util.Objects;

/**
 * A bearer credential that authorises this library to post to Discord.
 *
 * <p>Two forms are supported: a webhook, whose token sits in the request URL, and
 * a bot token, which travels in an {@code Authorization} header. The calling
 * plugin supplies one; this library never reads a credential from a file or an
 * environment variable on its own initiative.
 *
 * <p>Every implementation redacts itself in {@code toString()}. Anything holding
 * a credential must do the same — a plain record {@code toString()} would leak
 * the token into the first debug log or exception message that touches it.
 */
public sealed interface DiscordCredential
        permits DiscordCredential.Webhook, DiscordCredential.Bot {

    /**
     * Returns a short label naming the credential kind, safe to place in a log
     * line.
     *
     * @return {@code "webhook"} or {@code "bot"}; never {@code null} and never
     *         the credential itself
     */
    String kind();

    /**
     * A Discord webhook, identified by its numeric id and its token.
     *
     * <p>The token is part of the URL, so the URL is as sensitive as the token
     * and must never be logged in full.
     *
     * @param id    the webhook's numeric snowflake id, as it appears in the
     *              webhook URL
     * @param token the webhook token, the second path segment of the webhook URL
     */
    record Webhook(String id, String token) implements DiscordCredential {

        /**
         * Validates the components.
         *
         * @throws NullPointerException     if {@code id} or {@code token} is
         *                                  {@code null}
         * @throws IllegalArgumentException if {@code id} is not a numeric
         *                                  snowflake, or {@code token} is blank
         */
        public Webhook {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(token, "token");
            requireSnowflake(id, "webhook id");
            if (token.isBlank()) {
                throw new IllegalArgumentException("webhook token must not be blank");
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String kind() {
            return "webhook";
        }

        /**
         * Returns a redacted description that never contains the token.
         *
         * @return a string of the form {@code Webhook[id=123, token=***]}
         */
        @Override
        public String toString() {
            return "Webhook[id=" + id + ", token=***]";
        }
    }

    /**
     * A Discord bot and the channel it posts to. The token is sent as
     * {@code Authorization: Bot {token}}.
     *
     * @param token     the bot token issued by Discord for the application
     * @param channelId the numeric snowflake id of the channel to post to
     */
    record Bot(String token, String channelId) implements DiscordCredential {

        /**
         * Validates the components.
         *
         * @throws NullPointerException     if {@code token} or
         *                                  {@code channelId} is {@code null}
         * @throws IllegalArgumentException if {@code token} is blank, or
         *                                  {@code channelId} is not a numeric
         *                                  snowflake
         */
        public Bot {
            Objects.requireNonNull(token, "token");
            Objects.requireNonNull(channelId, "channelId");
            requireSnowflake(channelId, "channelId");
            if (token.isBlank()) {
                throw new IllegalArgumentException("bot token must not be blank");
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String kind() {
            return "bot";
        }

        /**
         * Returns a redacted description that never contains the token.
         *
         * @return a string of the form {@code Bot[channelId=123, token=***]}
         */
        @Override
        public String toString() {
            return "Bot[channelId=" + channelId + ", token=***]";
        }
    }

    /**
     * Throws unless a value is a Discord snowflake id.
     *
     * @param value the value to check
     * @param name  what it is, for the failure message
     * @throws IllegalArgumentException if it is empty or not all digits
     */
    private static void requireSnowflake(String value, String name) {
        if (value.isEmpty() || !value.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException(name + " must be a numeric snowflake");
        }
    }
}
