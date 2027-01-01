package io.github.mcengine.mclibs.bukkit.settings;

/** The AI key and models that every plugin uses, kept once as settings of MCLibs. */
final class SharedAgentDefaults {

    static final String YAML = """
        # The AI of every plugin. 'global' means what MCAgents uses. A change counts after a restart.
        agents:
          # The API key.
          token: global
          # The model for text.
          text: global
          # The model for image.
          image: global
          # The model for video.
          video: global
          # The model for speech.
          speech: global
          # The model for decisions.
          decisions: global
          # The model for embeddings.
          embeddings: global
          # The model for rerank.
          rerank: global
          # The model for transcription.
          transcription: global
          # The model for audio.
          audio: global
        """;

    private SharedAgentDefaults() {
    }
}
