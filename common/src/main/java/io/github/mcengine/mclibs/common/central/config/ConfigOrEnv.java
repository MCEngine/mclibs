package io.github.mcengine.mclibs.common.central.config;

import java.util.function.Function;

/**
 * Picks a setting from {@code config.yml}, or from the environment variable of
 * the same name when the config value is blank.
 */
public final class ConfigOrEnv {

    private ConfigOrEnv() {
    }

    /**
     * @param configValue the value read from {@code config.yml}, possibly {@code null}
     * @param envName     the environment variable to read when the config value is blank
     * @param env         reads an environment variable, such as {@code System::getenv}
     * @return the trimmed config value, else the trimmed environment value, else {@code ""}
     */
    public static String pick(String configValue, String envName, Function<String, String> env) {
        if (configValue != null && !configValue.isBlank()) {
            return configValue.trim();
        }
        String fromEnv = env.apply(envName);
        return fromEnv == null ? "" : fromEnv.trim();
    }
}
