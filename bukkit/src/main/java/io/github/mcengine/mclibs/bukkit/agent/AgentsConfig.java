package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reads the {@code agents} block of a plugin's {@code config.yml}.
 */
public final class AgentsConfig {

    private AgentsConfig() {
    }

    /**
     * Reads the block. A key that is not set is {@value AgentsSettings#GLOBAL}.
     *
     * @param config The root of {@code config.yml}.
     * @return The settings.
     */
    public static AgentsSettings read(ConfigurationSection config) {
        Map<Modality, String> models = new EnumMap<>(Modality.class);
        for (Modality modality : Modality.values()) {
            models.put(modality, config.getString("agents." + modality.key()));
        }
        return new AgentsSettings(config.getString("agents.token"), models);
    }

    /**
     * Reads the block and connects it to the running agent service.
     *
     * @param plugin The plugin.
     * @return The model and key its agent work runs on.
     */
    public static AgentAccess access(Plugin plugin) {
        return new AgentAccess(read(plugin.getConfig()), () -> AgentServices.find(plugin));
    }
}
