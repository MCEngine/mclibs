package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * The AI tools for the settings of one plugin. The AI never sees a credential: it reads only whether
 * one is set, and a person types a new one where the AI does not read.
 */
public final class SettingsTools {

    private static final int SHOWN_CHARACTERS = 80;
    private static final int SHOWN_COMMENT = 160;
    private static final String PATH = "\"path\":{\"type\":\"string\",\"description\":\"%s\"}";
    private static final String AFTER = " It counts after the server started again.";

    private SettingsTools() {
    }

    /**
     * Creates the tools.
     *
     * @param plugin     The plugin name, whose settings are loaded.
     * @param permission The node all of them need.
     * @return The tools that read, change and ask for settings.
     */
    public static List<AgentTool> of(String plugin, String permission) {
        PluginSettings settings = PluginSettings.of(plugin).orElseThrow(() ->
                new IllegalStateException(plugin + " loaded no settings"));
        if (settings.defaults().getKeys(false).isEmpty()) {
            return List.of();
        }
        String prefix = plugin.toLowerCase(Locale.ROOT);
        return List.of(
                new FunctionTool(prefix + "_read_settings",
                        "Shows the settings of " + plugin + " with what each one does. Credentials show only whether they are set.",
                        schema("", PATH.formatted("Only this setting or block, in full. Leave it out for all.")),
                        "settings", permission, false,
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> read(settings, ToolArguments.text(arguments, "path")))),
                new FunctionTool(prefix + "_change_setting",
                        "Changes one setting of " + plugin + ". Read the settings first for its path. Not for a token, key or"
                                + " password: use " + prefix + "_ask_secret_setting.",
                        schema("\"path\"", PATH.formatted("The path, such as queue.workers."),
                                "\"value\":{\"type\":\"string\",\"description\":\"The new value. A list or a block is JSON."
                                        + " Leave it out to go back to the default.\"}"),
                        "settings", permission, true,
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> change(settings, arguments))),
                new FunctionTool(prefix + "_ask_secret_setting",
                        "Asks the person in the game to type a token, key or password of " + plugin + ", and saves it. You are only"
                                + " told whether it was saved. Never ask for a credential in any other way.",
                        schema("\"path\"", PATH.formatted("The path, such as version_check.token.")),
                        "settings", permission, false,
                        (arguments, caller) -> ask(plugin, settings, ToolArguments.text(arguments, "path"), caller)));
    }

    private static String schema(String required, String... properties) {
        return "{\"type\":\"object\",\"properties\":{" + String.join(",", properties) + "},\"required\":[" + required + "]}";
    }

    private static String change(PluginSettings settings, Map<String, Object> arguments) {
        String path = ToolArguments.text(arguments, "path");
        Object value = arguments.get("value");
        if (value == null) {
            settings.reset(path);
            return "Back to the default." + AFTER;
        }
        Object fitted = settings.fit(path, value);
        if (PluginSettings.hasSecret(path, fitted) && !fitted.equals(settings.defaults().get(path))) {
            return "Refused: this setting is a credential. Ask the person for it with the tool made for that.";
        }
        settings.set(path, fitted);
        return "Saved." + AFTER + (settings.defaults().isSet(path) ? "" : " It is no known setting, so check its name unless you added a new entry.");
    }

    private static CompletableFuture<String> ask(String plugin, PluginSettings settings, String path, ToolCaller caller) {
        if (!SettingValues.isSecret(path) || !settings.defaults().isSet(path)) {
            return CompletableFuture.completedFuture("There is no credential setting '" + path + "'.");
        }
        return SecretQuestion.INSTANCE.ask(caller, path + " of " + plugin).thenApply(answer -> answer.map(secret -> {
            settings.set(path, secret);
            return "Success: the person typed it and it was saved." + AFTER;
        }).orElse("Failed: the person cancelled or did not answer in time. Nothing changed."));
    }

    private static String read(PluginSettings settings, String path) {
        FileConfiguration saved = settings.saved();
        String lines = saved.getKeys(true).stream()
                .filter(key -> path.isEmpty() || key.equals(path) || key.startsWith(path + '.'))
                .filter(key -> !(saved.get(key) instanceof ConfigurationSection block) || !block.getKeys(false).isEmpty())
                .map(key -> line(key, saved.get(key), settings.defaults(), !path.isEmpty()))
                .collect(Collectors.joining("\n"));
        return lines.isEmpty() ? "There is no setting '" + path + "'." : lines;
    }

    private static String line(String path, Object value, FileConfiguration defaults, boolean full) {
        // The line of a banner says nothing.
        String about = defaults.getComments(path).stream().filter(Objects::nonNull).map(String::trim)
                .filter(text -> text.chars().anyMatch(Character::isLetter)).collect(Collectors.joining(" "));
        if (!full && about.length() > SHOWN_COMMENT) {
            about = about.substring(0, SHOWN_COMMENT) + "...";
        }
        String comment = about.isEmpty() ? "" : "  # " + about;
        if (value instanceof ConfigurationSection) {
            return path + ":" + comment;
        }
        if (SettingValues.isSecret(path) && value instanceof String text) {
            // A default such as "global" is no secret, and tells the AI what counts.
            String shown = text.isEmpty() ? "not set" : value.equals(defaults.get(path)) ? text + " (default)" : "set, hidden";
            return path + " = " + shown + comment;
        }
        String json = SettingValues.toJson(value);
        return path + " = " + (full || json.length() <= SHOWN_CHARACTERS ? json : json.substring(0, SHOWN_CHARACTERS) + "...") + comment;
    }
}
