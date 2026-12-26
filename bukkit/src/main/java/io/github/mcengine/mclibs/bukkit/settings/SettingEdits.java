package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.concurrent.CompletableFuture;

/** Changes settings for a person or an AI, and says how it went. */
final class SettingEdits {

    private static final String AFTER = " It counts after the server started again.";
    /** Removes an entry. No setting can hold it. */
    private static final String NOTHING = "null";

    private SettingEdits() {
    }

    /** Saves a value; without one the setting goes back to its default. */
    static String change(PluginSettings settings, String path, Object value) {
        if (value == null) {
            settings.reset(path);
            return "Back to the default." + AFTER;
        }
        if (NOTHING.equals(value) && !(settings.defaults().get(path) instanceof String)) {
            return remove(settings, path);
        }
        Object fitted = settings.fit(path, value);
        if (PluginSettings.hasSecret(path, fitted) && !fitted.equals(settings.defaults().get(path))) {
            return "Refused: this setting is a credential. It must be typed when asked for: an AI has a tool for that, a person"
                    + " uses /mclibs settings secret.";
        }
        settings.set(path, fitted);
        return "Saved." + AFTER + (settings.defaults().isSet(path) ? "" : " It is no known setting, so check its name unless you added a new entry.");
    }

    /** Removes an entry of a block. */
    static String remove(PluginSettings settings, String path) {
        settings.remove(path);
        return "Removed." + AFTER;
    }

    /** Lets a person type a credential, which nobody else gets to see. */
    static CompletableFuture<String> ask(String plugin, PluginSettings settings, String path, ToolCaller caller) {
        if (!SettingValues.isSecret(path) || !settings.defaults().isSet(path)) {
            return CompletableFuture.completedFuture("There is no credential setting '" + path + "'.");
        }
        return SecretQuestion.INSTANCE.ask(caller, path + " of " + plugin).thenApply(answer -> answer.map(secret -> {
            settings.set(path, secret);
            return "Success: the person typed it and it was saved." + AFTER;
        }).orElse("Failed: the person cancelled or did not answer in time. Nothing changed."));
    }
}
