package io.github.mcengine.mclibs.api.agent;

/**
 * One earlier message of a conversation.
 *
 * @param role    Who wrote it, {@code user} or {@code assistant}.
 * @param content The message text.
 */
public record ChatTurn(String role, String content) {
}
