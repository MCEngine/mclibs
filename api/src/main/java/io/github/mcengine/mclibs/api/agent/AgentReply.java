package io.github.mcengine.mclibs.api.agent;

/**
 * An agent's answer and what it cost.
 *
 * @param content          The answer text.
 * @param promptTokens     The tokens the request used.
 * @param completionTokens The tokens the answer used.
 * @param totalTokens      The tokens used in total.
 */
public record AgentReply(String content, int promptTokens, int completionTokens, int totalTokens) {
}
