package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reads the API key and the models that every plugin shares: the {@code agents} settings of MCLibs.
 */
public final class AgentsConfig {

    private AgentsConfig() {
    }

    /**
     * Reads the shared settings from the database, so call it while a plugin starts. A key that is not set is
     * {@value AgentsSettings#GLOBAL}.
     *
     * @return The settings.
     */
    public static AgentsSettings shared() {
        return PluginSettings.of("MCLibs").map(settings -> read(settings.saved()))
                .orElseGet(() -> new AgentsSettings(null, Map.of()));
    }

    static AgentsSettings read(ConfigurationSection config) {
        Map<Modality, String> models = new EnumMap<>(Modality.class);
        for (Modality modality : Modality.values()) {
            models.put(modality, config.getString("agents." + modality.key()));
        }
        return new AgentsSettings(config.getString("agents.token"), models);
    }

    /**
     * Connects the shared settings to the running agent service.
     *
     * @param plugin The plugin.
     * @return The model and key its agent work runs on.
     */
    public static AgentAccess access(Plugin plugin) {
        return new AgentAccess(shared(), () -> AgentServices.find(plugin));
    }
}
