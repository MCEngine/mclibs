package io.github.mcengine.mclibs.api.agent;

import java.util.Locale;

/**
 * The kinds of AI work a model can be chosen for, each read from
 * {@code agents.{key}} in the settings of a plugin.
 */
public enum Modality {
    /** Chat and text generation. */
    TEXT,
    /** Image generation and understanding. */
    IMAGE,
    /** Video generation and understanding. */
    VIDEO,
    /** Text to speech. */
    SPEECH,
    /** Short yes or no and classification decisions. */
    DECISIONS,
    /** Vector embeddings. */
    EMBEDDINGS,
    /** Reranking search results. */
    RERANK,
    /** Speech to text. */
    TRANSCRIPTION,
    /** Audio generation and understanding. */
    AUDIO;

    /** {@return the lower-case configuration key, such as {@code text}} */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
