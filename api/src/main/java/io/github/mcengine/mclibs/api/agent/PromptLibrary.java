package io.github.mcengine.mclibs.api.agent;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The saved prompts of the server and of each account.
 */
public interface PromptLibrary {

    /** {@return the ids of the server's prompts} */
    List<String> serverPromptIds();

    /**
     * Finds one of the server's prompts.
     *
     * @param id The prompt id.
     * @return The prompt, empty when there is none.
     */
    Optional<SavedPrompt> serverPrompt(String id);

    /**
     * Lists the prompts an account saved.
     *
     * @param caller The account.
     * @return A future holding the prompts.
     */
    CompletableFuture<List<SavedPrompt>> accountPrompts(ToolCaller caller);

    /**
     * Finds one of an account's prompts.
     *
     * @param caller The account.
     * @param id     The prompt id.
     * @return A future holding the prompt, empty when there is none.
     */
    CompletableFuture<Optional<SavedPrompt>> accountPrompt(ToolCaller caller, String id);

    /**
     * Reads the server's prompts again from where they are kept.
     *
     * @return True when they were read.
     */
    boolean reload();
}
