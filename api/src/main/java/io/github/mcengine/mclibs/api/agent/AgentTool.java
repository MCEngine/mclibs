package io.github.mcengine.mclibs.api.agent;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * A tool an AI agent can call.
 *
 * <p>Any plugin implements it and hands it to {@link AgentService#registerTool}.</p>
 */
public interface AgentTool {

    /**
     * The category of a tool that gives a player something, such as a title or money. Another plugin may offer it as
     * a reward and run it later as the server, with {@code {player}} in its arguments replaced by the player.
     */
    String REWARD_CATEGORY = "reward";

    /** {@return the unique snake_case name the AI calls the tool by} */
    String getName();

    /** {@return what the tool does, written for the AI model} */
    String getDescription();

    /** {@return the JSON schema of the arguments the tool accepts} */
    String getParametersJsonSchema();

    /** {@return the ids of the categories the tool belongs to} */
    List<String> getCategories();

    /**
     * Gets the permission node a player needs before the tool is offered to the
     * AI or run for them. Operators always pass and the server is never
     * restricted.
     *
     * @return The node.
     */
    String getPermission();

    /**
     * Tells whether a person has to confirm each call. The AI reads text that
     * players wrote, so it must not install a plugin, change a key or change
     * other data that matters only because a text told it to.
     *
     * @return True for a tool the AI provider runs only after the caller confirmed the call.
     */
    default boolean needsConfirmation() {
        return false;
    }

    /**
     * Runs the tool. It may be called from any thread.
     *
     * @param arguments The arguments the AI passed; never null.
     * @param caller    The account the AI acts for; never null.
     * @return A future holding the text sent back to the AI.
     */
    CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller);
}
