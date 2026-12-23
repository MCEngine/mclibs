package io.github.mcengine.mclibs.common.discord;

import java.util.Objects;

/**
 * An immutable message to post to a Discord channel.
 *
 * <p>Limits are checked here rather than at the transport, so a caller learns
 * that a message is too long before a request is made and without waiting for
 * Discord to reject it.
 *
 * <p>Build one with {@link #of(String)} for the common case, or with
 * {@link #builder(String)} when username, avatar, or mention permissions matter.
 * A builder keeps the constructor stable as fields are added later.
 *
 * @param content         the message body; never blank, never longer than
 *                        {@link #MAX_CONTENT_LENGTH}
 * @param username        the display name to post under, or {@code null} to use
 *                        the webhook's configured name; ignored for bot
 *                        credentials
 * @param avatarUrl       the avatar to post with, or {@code null} to use the
 *                        configured one; ignored for bot credentials
 * @param allowedMentions which mentions Discord may resolve; never {@code null}
 * @param tts             whether Discord should read the message aloud
 */
public record DiscordMessage(
        String content,
        String username,
        String avatarUrl,
        AllowedMentions allowedMentions,
        boolean tts) {

    /** Discord's maximum message content length, in characters. */
    public static final int MAX_CONTENT_LENGTH = 2000;

    /**
     * Validates the components.
     *
     * @throws NullPointerException     if {@code content} or
     *                                  {@code allowedMentions} is {@code null}
     * @throws IllegalArgumentException if {@code content} is blank or longer
     *                                  than {@link #MAX_CONTENT_LENGTH}
     */
    public DiscordMessage {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(allowedMentions, "allowedMentions");
        if (content.isBlank()) {
            throw new IllegalArgumentException("content must not be blank");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException(
                    "content exceeds " + MAX_CONTENT_LENGTH + " characters: " + content.length());
        }
    }

    /**
     * Creates a plain message that resolves no mentions.
     *
     * @param content the message body
     * @return a message with no username override, no avatar override, no
     *         mentions permitted, and text-to-speech off
     * @throws NullPointerException     if {@code content} is {@code null}
     * @throws IllegalArgumentException if {@code content} is blank or too long
     */
    public static DiscordMessage of(String content) {
        return new DiscordMessage(content, null, null, AllowedMentions.none(), false);
    }

    /**
     * Starts building a message.
     *
     * @param content the message body
     * @return a builder seeded with {@code content} and safe defaults
     * @throws NullPointerException if {@code content} is {@code null}
     */
    public static Builder builder(String content) {
        return new Builder(content);
    }

    /**
     * Collects the optional parts of a message before constructing it.
     *
     * <p>Not thread-safe; build a message on one thread and share the result,
     * which is immutable.
     */
    public static final class Builder {

        /** The message body being built. */
        private final String content;

        /** The display-name override, or {@code null} for none. */
        private String username;

        /** The avatar override, or {@code null} for none. */
        private String avatarUrl;

        /** Which mentions Discord may resolve; defaults to none. */
        private AllowedMentions allowedMentions = AllowedMentions.none();

        /** Whether Discord should read the message aloud. */
        private boolean tts;

        /**
         * Creates a builder for the given body.
         *
         * @param content the message body
         * @throws NullPointerException if {@code content} is {@code null}
         */
        private Builder(String content) {
            this.content = Objects.requireNonNull(content, "content");
        }

        /**
         * Sets the display name to post under.
         *
         * @param value the display name, or {@code null} to leave it unset
         * @return this builder
         */
        public Builder username(String value) {
            this.username = value;
            return this;
        }

        /**
         * Sets the avatar to post with.
         *
         * @param value the avatar URL, or {@code null} to leave it unset
         * @return this builder
         */
        public Builder avatarUrl(String value) {
            this.avatarUrl = value;
            return this;
        }

        /**
         * Sets which mentions Discord may resolve.
         *
         * @param value the mention permissions
         * @return this builder
         * @throws NullPointerException if {@code value} is {@code null}
         */
        public Builder allowedMentions(AllowedMentions value) {
            this.allowedMentions = Objects.requireNonNull(value, "allowedMentions");
            return this;
        }

        /**
         * Sets whether Discord should read the message aloud.
         *
         * @param value {@code true} to enable text-to-speech
         * @return this builder
         */
        public Builder tts(boolean value) {
            this.tts = value;
            return this;
        }

        /**
         * Builds the immutable message.
         *
         * @return the message
         * @throws IllegalArgumentException if the body is blank or too long
         */
        public DiscordMessage build() {
            return new DiscordMessage(content, username, avatarUrl, allowedMentions, tts);
        }
    }
}
