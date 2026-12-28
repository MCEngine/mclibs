package io.github.mcengine.mclibs.common.log;

/** Says what a call of the storage of a plugin changed. Each plugin has one, because only it knows its storage. */
@FunctionalInterface
public interface ChangeDescriber {

    /**
     * Describes a call after it ended.
     *
     * @param method    The name of the method of the storage interface.
     * @param arguments What it was called with; empty when it takes nothing.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads. Whether it worked, and why not, is added to it.
     */
    LogDraft describe(String method, Object[] arguments, Object answer);
}
