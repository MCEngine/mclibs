package io.github.mcengine.mclibs.api.agent;

import java.util.List;

/**
 * A prompt saved under a name.
 *
 * @param id     The name.
 * @param prompt The prompt text.
 * @param tools  The names of the only tools it may use; empty for no restriction.
 */
public record SavedPrompt(String id, String prompt, List<String> tools) {

    /** Copies the tool names, so the record never changes. */
    public SavedPrompt {
        tools = tools == null ? List.of() : List.copyOf(tools);
    }
}
