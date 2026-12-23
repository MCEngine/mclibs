package io.github.mcengine.mclibs.api.access;

import java.util.List;
import java.util.Objects;

/**
 * The answer to "may this account enter this place?".
 *
 * @param outcome             why
 * @param requiredMemberships its required membership types, empty when it has none
 */
public record AccessDecision(AccessOutcome outcome, List<String> requiredMemberships) {

    /**
     * Copies the list.
     */
    public AccessDecision {
        Objects.requireNonNull(outcome, "outcome");
        requiredMemberships = requiredMemberships == null ? List.of() : List.copyOf(requiredMemberships);
    }

    /** @return {@code true} when the account may enter */
    public boolean allowed() {
        return outcome.allowed();
    }
}
