package io.github.mcengine.mclibs.api.agent;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * One request to an agent. Build it with {@link #of} and the {@code with}
 * methods.
 *
 * @param caller   The account the request is made for.
 * @param model    The model that answers.
 * @param token    The API key to spend; blank to spend the caller's own.
 * @param prompt   The prompt, or the next message of a conversation.
 * @param history  The earlier turns, oldest first; empty for a single prompt.
 * @param tools    Exactly the tools the agent may call; null to let the service
 *                 choose from every tool the caller may use.
 * @param progress Receives progress reports while the agent works, on any thread.
 * @param followUps The messages added while the agent works.
 */
public record AgentRequest(ToolCaller caller, String model, String token, String prompt, List<ChatTurn> history,
                           List<AgentTool> tools, Consumer<String> progress, FollowUps followUps) {

    /** Fills in the optional parts and copies the lists. */
    public AgentRequest {
        Objects.requireNonNull(caller, "caller");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(prompt, "prompt");
        token = token == null ? "" : token;
        history = history == null ? List.of() : List.copyOf(history);
        tools = tools == null ? null : List.copyOf(tools);
        progress = progress == null ? report -> { } : progress;
        followUps = followUps == null ? new FollowUps() : followUps;
    }

    /**
     * Starts a request that spends the caller's own key.
     *
     * @param caller The account the request is made for.
     * @param model  The model that answers.
     * @param prompt The prompt.
     * @return The request.
     */
    public static AgentRequest of(ToolCaller caller, String model, String prompt) {
        return new AgentRequest(caller, model, null, prompt, null, null, null, null);
    }

    /**
     * Spends a given key instead of the caller's own.
     *
     * @param key The API key.
     * @return The changed request.
     */
    public AgentRequest withToken(String key) {
        return new AgentRequest(this.caller, this.model, key, this.prompt, this.history, this.tools, this.progress, this.followUps);
    }

    /**
     * Continues a conversation.
     *
     * @param turns The earlier turns, oldest first.
     * @return The changed request.
     */
    public AgentRequest withHistory(List<ChatTurn> turns) {
        return new AgentRequest(this.caller, this.model, this.token, this.prompt, turns, this.tools, this.progress, this.followUps);
    }

    /**
     * Restricts the agent to exactly the given tools.
     *
     * @param only The tools; they need not be registered.
     * @return The changed request.
     */
    public AgentRequest withTools(List<? extends AgentTool> only) {
        return new AgentRequest(this.caller, this.model, this.token, this.prompt, this.history,
                List.copyOf(only), this.progress, this.followUps);
    }

    /**
     * Listens to progress reports.
     *
     * @param listener Receives each report.
     * @return The changed request.
     */
    public AgentRequest withProgress(Consumer<String> listener) {
        return new AgentRequest(this.caller, this.model, this.token, this.prompt, this.history, this.tools, listener, this.followUps);
    }

    /**
     * Lets a person add messages while the agent works.
     *
     * @param messages Where the messages are offered.
     * @return The changed request.
     */
    public AgentRequest withFollowUps(FollowUps messages) {
        return new AgentRequest(this.caller, this.model, this.token, this.prompt, this.history, this.tools,
                this.progress, messages);
    }

    /** Leaves the key out, so logging a request never exposes it. */
    @Override
    public String toString() {
        return "AgentRequest[caller=" + this.caller + ", model=" + this.model + "]";
    }
}
