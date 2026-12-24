package io.github.mcengine.mclibs.api.agent;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The model and the API key a plugin's agent work runs on. A setting that is
 * {@value AgentsSettings#GLOBAL} is read from the running agent service at every call.
 *
 * @param settings The plugin's own {@code agents} block.
 * @param service  Finds the running agent service.
 */
public record AgentAccess(AgentsSettings settings, Supplier<Optional<AgentService>> service) {

    /**
     * Resolves the model of a modality.
     *
     * @param modality The modality.
     * @return The model, blank when it is {@value AgentsSettings#GLOBAL} and the service has none.
     */
    public String model(Modality modality) {
        return this.settings.resolveModel(modality, this.service.get());
    }

    /** {@return the API key, blank when it is global and the service has none} */
    public String token() {
        return this.settings.resolveToken(this.service.get());
    }
}
