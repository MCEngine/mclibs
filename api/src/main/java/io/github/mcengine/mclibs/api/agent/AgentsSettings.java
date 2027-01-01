package io.github.mcengine.mclibs.api.agent;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The API key and the model per modality that every plugin shares.
 *
 * <p>{@value #GLOBAL}, the value of every unset key, means "whatever the running
 * {@link AgentService} is configured with". Any other value is used as written.</p>
 *
 * @param token  The configured key; {@value #GLOBAL} when unset.
 * @param models The configured model per modality; {@value #GLOBAL} when unset.
 */
public record AgentsSettings(String token, Map<Modality, String> models) {

    /** The value that defers a setting to the agent service. */
    public static final String GLOBAL = "global";

    /** Gives every modality a value and lower-cases models, so one model has one name. A {@code provider:model} name keeps its case. */
    public AgentsSettings {
        token = (token == null || token.isBlank()) ? GLOBAL : token.trim();
        Map<Modality, String> normalized = new EnumMap<>(Modality.class);
        for (Modality modality : Modality.values()) {
            String model = normalize(models == null ? null : models.get(modality));
            normalized.put(modality, model.isEmpty() ? GLOBAL : model);
        }
        models = Collections.unmodifiableMap(normalized);
    }

    /**
     * Gets the configured model of a modality.
     *
     * @param modality The modality.
     * @return The model as configured, or {@value #GLOBAL}.
     */
    public String model(Modality modality) {
        return this.models.get(modality);
    }

    /**
     * Reports whether a modality's model defers to the agent service.
     *
     * @param modality The modality.
     * @return True when it is {@value #GLOBAL}.
     */
    public boolean globalModel(Modality modality) {
        return GLOBAL.equals(model(modality));
    }

    /** {@return whether the key defers to the agent service} */
    public boolean globalToken() {
        return GLOBAL.equalsIgnoreCase(this.token);
    }

    /**
     * Resolves the model a modality runs on.
     *
     * @param modality The modality.
     * @param service  The running agent service, if any.
     * @return The model, blank when it is {@value #GLOBAL} and the service has none.
     */
    public String resolveModel(Modality modality, Optional<AgentService> service) {
        return globalModel(modality) ? normalize(service.map(s -> s.model(modality)).orElse(null)) : model(modality);
    }

    /**
     * Resolves the API key this plugin runs on.
     *
     * @param service The running agent service, if any.
     * @return The key, blank when it is {@value #GLOBAL} and the service has none.
     */
    public String resolveToken(Optional<AgentService> service) {
        return globalToken() ? service.map(AgentService::token).orElse("").trim() : this.token;
    }

    /** Leaves the key out, so logging the settings never exposes it. */
    @Override
    public String toString() {
        return "AgentsSettings[token=" + (globalToken() ? GLOBAL : "***") + ", models=" + this.models + "]";
    }

    private static String normalize(String model) {
        String written = model == null ? "" : model.trim();
        return written.matches("[^/:]+:.+") ? written : written.toLowerCase(Locale.ROOT);
    }
}
