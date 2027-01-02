package io.github.mcengine.mclibs.api.agent;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The AI provider of the server. MCAgents implements it and registers it with
 * Bukkit's services manager, so a plugin uses it without depending on MCAgents.
 */
public interface AgentService {

    /**
     * Gets the model the service is configured with for a modality.
     *
     * @param modality The modality.
     * @return The model, blank when none is configured.
     */
    String model(Modality modality);

    /** {@return the server's API key, blank when none is configured} */
    String token();

    /** {@return the base URL of the OpenRouter compatible API requests go to} */
    String url();

    /**
     * Adds a tool category.
     *
     * @param id          The category id.
     * @param description What its tools do, written for the AI model.
     */
    void registerCategory(String id, String description);

    /**
     * Offers a tool to every agent. A tool with the same name is replaced.
     *
     * @param tool The tool.
     */
    void registerTool(AgentTool tool);

    /**
     * Finds a registered tool.
     *
     * @param name The tool name.
     * @return The tool, empty when nothing is registered under the name.
     */
    Optional<AgentTool> tool(String name);

    /**
     * Lists the tools of one category, such as {@link AgentTool#REWARD_CATEGORY}.
     *
     * @param category The category id.
     * @return The tools; empty when the provider cannot list them.
     */
    default List<AgentTool> tools(String category) {
        return List.of();
    }

    /**
     * Resolves what a caller's requests run on.
     *
     * @param caller The caller.
     * @return A future holding the credential, empty when the caller has no model.
     */
    CompletableFuture<Optional<AgentCredential>> resolveCredential(ToolCaller caller);

    /**
     * Sends a request to an agent.
     *
     * @param request The request.
     * @return A future holding the reply; it fails when the request could not be answered.
     */
    CompletableFuture<AgentReply> send(AgentRequest request);

    /**
     * Saves a finished conversation to the service's own log.
     *
     * @param caller      The account it was held for.
     * @param model       The model that answered.
     * @param transcript  The conversation as text.
     * @param totalTokens The tokens it used.
     * @return A future that completes once it is saved.
     */
    CompletableFuture<Void> log(ToolCaller caller, String model, String transcript, int totalTokens);

    /** {@return the saved prompts} */
    PromptLibrary prompts();
}
