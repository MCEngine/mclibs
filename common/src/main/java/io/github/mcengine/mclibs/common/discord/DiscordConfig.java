package io.github.mcengine.mclibs.common.discord;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/**
 * Tunable settings for a {@link DiscordApi} instance.
 *
 * <p>Every value has a default that is safe on a Minecraft server, so the common
 * case is {@link #defaults()}. Callers override only what they need, through
 * the {@code with*} methods.
 *
 * @param baseUri            the Discord API root; overridable so tests can point
 *                           the client at a loopback stub
 * @param connectTimeout     how long to wait for a connection before failing
 * @param requestTimeout     how long to wait for a response before failing
 * @param queueCapacity      how many messages may wait for dispatch before the
 *                           queue starts dropping
 * @param maxAttempts        how many times a single message is attempted,
 *                           including the first try
 * @param initialBackoff     the base delay before the first retry; subsequent
 *                           delays grow exponentially
 * @param maxTotalRetryTime  the ceiling on the total time spent retrying one
 *                           message, so a send can never hang indefinitely
 */
public record DiscordConfig(
        URI baseUri,
        Duration connectTimeout,
        Duration requestTimeout,
        int queueCapacity,
        int maxAttempts,
        Duration initialBackoff,
        Duration maxTotalRetryTime) {

    /** Discord's public API root, pinned to the version this library speaks. */
    public static final URI DEFAULT_BASE_URI = URI.create("https://discord.com/api/v10");

    /** The settings used when a caller does not supply any. */
    private static final DiscordConfig DEFAULTS = new DiscordConfig(
            DEFAULT_BASE_URI,
            Duration.ofSeconds(5),
            Duration.ofSeconds(10),
            256,
            4,
            Duration.ofMillis(500),
            Duration.ofSeconds(60));

    /**
     * Validates the components.
     *
     * @throws NullPointerException     if any reference component is
     *                                  {@code null}
     * @throws IllegalArgumentException if a duration is negative or zero, or a
     *                                  count is below one
     */
    public DiscordConfig {
        Objects.requireNonNull(baseUri, "baseUri");
        requirePositive(connectTimeout, "connectTimeout");
        requirePositive(requestTimeout, "requestTimeout");
        requirePositive(initialBackoff, "initialBackoff");
        requirePositive(maxTotalRetryTime, "maxTotalRetryTime");
        if (queueCapacity < 1) {
            throw new IllegalArgumentException("queueCapacity must be at least 1");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
    }

    /**
     * Returns the default settings.
     *
     * @return a shared instance: Discord's public API, five- and ten-second
     *         timeouts, a 256-message queue, four attempts, and a sixty-second
     *         retry ceiling
     */
    public static DiscordConfig defaults() {
        return DEFAULTS;
    }

    /**
     * Returns a copy pointing at a different API root.
     *
     * <p>Tests use this to aim the client at a loopback stub instead of Discord.
     *
     * @param value the API root to use
     * @return a copy with {@code baseUri} replaced
     * @throws NullPointerException if {@code value} is {@code null}
     */
    public DiscordConfig withBaseUri(URI value) {
        return new DiscordConfig(value, connectTimeout, requestTimeout,
                queueCapacity, maxAttempts, initialBackoff, maxTotalRetryTime);
    }

    /**
     * Returns a copy with a different queue bound.
     *
     * @param value how many messages may wait for dispatch
     * @return a copy with {@code queueCapacity} replaced
     * @throws IllegalArgumentException if {@code value} is below one
     */
    public DiscordConfig withQueueCapacity(int value) {
        return new DiscordConfig(baseUri, connectTimeout, requestTimeout,
                value, maxAttempts, initialBackoff, maxTotalRetryTime);
    }

    /**
     * Returns a copy with a different attempt ceiling.
     *
     * @param value how many times one message is attempted, including the first
     * @return a copy with {@code maxAttempts} replaced
     * @throws IllegalArgumentException if {@code value} is below one
     */
    public DiscordConfig withMaxAttempts(int value) {
        return new DiscordConfig(baseUri, connectTimeout, requestTimeout,
                queueCapacity, value, initialBackoff, maxTotalRetryTime);
    }

    /**
     * Returns a copy with a different base retry delay.
     *
     * @param value the delay before the first retry
     * @return a copy with {@code initialBackoff} replaced
     * @throws NullPointerException     if {@code value} is {@code null}
     * @throws IllegalArgumentException if {@code value} is not positive
     */
    public DiscordConfig withInitialBackoff(Duration value) {
        return new DiscordConfig(baseUri, connectTimeout, requestTimeout,
                queueCapacity, maxAttempts, value, maxTotalRetryTime);
    }

    /**
     * Throws unless the duration is present and strictly positive.
     *
     * @param value the duration to check
     * @param name  the component name, used in the failure message
     * @throws NullPointerException     if {@code value} is {@code null}
     * @throws IllegalArgumentException if {@code value} is zero or negative
     */
    private static void requirePositive(Duration value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }
}
