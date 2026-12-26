package io.github.mcengine.mclibs.bukkit.config;

import io.github.mcengine.mclibs.common.central.config.CentralEndpoint;
import io.github.mcengine.mclibs.common.central.config.ConfigOrEnv;
import org.bukkit.configuration.ConfigurationSection;

import java.util.function.Function;

/**
 * Reads the {@code central:} block of the settings of a plugin. A blank
 * {@code MCCENTRAL_SERVER_URL} or {@code MCCENTRAL_SERVER_API_KEY} is read from
 * the environment variable of the same name.
 */
public final class CentralSettings {

    private CentralSettings() {
    }

    /**
     * @param central the {@code central:} section, or {@code null} when it is missing
     * @param env     reads an environment variable, such as {@code System::getenv}
     * @return the endpoint; its URL or key is blank when neither place sets it
     */
    public static CentralEndpoint read(ConfigurationSection central, Function<String, String> env) {
        String url = central != null ? central.getString(CentralEndpoint.URL_NAME) : null;
        String apiKey = central != null ? central.getString(CentralEndpoint.API_KEY_NAME) : null;
        int timeout = central != null
                ? central.getInt("timeout_seconds", CentralEndpoint.DEFAULT_TIMEOUT_SECONDS)
                : CentralEndpoint.DEFAULT_TIMEOUT_SECONDS;
        return new CentralEndpoint(
                ConfigOrEnv.pick(url, CentralEndpoint.URL_NAME, env),
                ConfigOrEnv.pick(apiKey, CentralEndpoint.API_KEY_NAME, env),
                timeout);
    }
}
