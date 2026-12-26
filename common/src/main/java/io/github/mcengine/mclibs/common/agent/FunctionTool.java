package io.github.mcengine.mclibs.common.agent;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * An AI tool made of its texts and one function, for a plugin that brings several small ones.
 *
 * @param name        The name the AI calls it by.
 * @param description What it does, written for the AI.
 * @param schema      The JSON schema of its arguments.
 * @param category    The id of its category.
 * @param permission  The node a player needs.
 * @param confirmed   Whether a person confirms each call.
 * @param work        Does the job for the arguments and the caller.
 */
public record FunctionTool(String name, String description, String schema, String category, String permission,
                           boolean confirmed,
                           BiFunction<Map<String, Object>, ToolCaller, CompletableFuture<String>> work)
        implements AgentTool {

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getDescription() {
        return this.description;
    }

    @Override
    public String getParametersJsonSchema() {
        return this.schema;
    }

    @Override
    public List<String> getCategories() {
        return List.of(this.category);
    }

    @Override
    public String getPermission() {
        return this.permission;
    }

    @Override
    public boolean needsConfirmation() {
        return this.confirmed;
    }

    /** {@inheritDoc} A failure becomes a text the AI can act on. */
    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        try {
            return this.work.apply(arguments, caller).exceptionally(FunctionTool::failure);
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture(failure(e));
        }
    }

    private static String failure(Throwable error) {
        return "It did not work: " + ErrorText.of(error);
    }
}
