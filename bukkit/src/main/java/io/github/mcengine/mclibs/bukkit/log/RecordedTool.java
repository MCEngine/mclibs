package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * An AI tool of a plugin that records each call. What the tool changes is then recorded as done by the AI, for the player it
 * works for. The arguments are not recorded, only their names: a person may have told them to the AI.
 *
 * @param tool The tool.
 * @param log  The log of the plugin.
 */
public record RecordedTool(AgentTool tool, PluginLog log) implements AgentTool {

    @Override
    public String getName() {
        return this.tool.getName();
    }

    @Override
    public String getDescription() {
        return this.tool.getDescription();
    }

    @Override
    public String getParametersJsonSchema() {
        return this.tool.getParametersJsonSchema();
    }

    @Override
    public List<String> getCategories() {
        return this.tool.getCategories();
    }

    @Override
    public String getPermission() {
        return this.tool.getPermission();
    }

    @Override
    public boolean needsConfirmation() {
        return this.tool.needsConfirmation();
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        LogContext context = LogContext.start(LogActor.ai(caller.playerUuid().orElse(null)));
        long start = System.nanoTime();
        try {
            return context.call(() -> this.tool.execute(arguments, caller))
                    .whenComplete((answer, error) -> context.run(() -> ended(arguments, error, start)));
        } catch (RuntimeException e) {
            context.run(() -> ended(arguments, e, start));
            throw e;
        }
    }

    private void ended(Map<String, Object> arguments, Throwable error, long start) {
        this.log.record(LogDraft.activity("ai.tool_used").source("ai").severity(error == null ? LogSeverity.INFO : LogSeverity.WARNING)
                .with("tool", getName()).with("arguments", arguments.isEmpty() ? null : String.join(" ", arguments.keySet()))
                .with("result", error == null ? "done" : "failed").with("ms", (System.nanoTime() - start) / 1_000_000));
    }
}
