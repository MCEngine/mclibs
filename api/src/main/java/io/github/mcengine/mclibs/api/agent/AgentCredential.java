package io.github.mcengine.mclibs.api.agent;

/**
 * What a caller's requests run on.
 *
 * @param model  The model that answers.
 * @param hasKey Whether the caller has an API key to run with. The key itself is
 *               never handed out.
 */
public record AgentCredential(String model, boolean hasKey) {
}
