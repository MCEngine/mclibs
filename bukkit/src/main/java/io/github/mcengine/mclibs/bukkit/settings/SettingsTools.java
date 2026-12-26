package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * The AI tools for the settings of one plugin. The AI never sees a credential: it reads only whether
 * one is set, and a person types a new one where the AI does not read.
 */
public final class SettingsTools {

    private static final String PATH = "\"path\":{\"type\":\"string\",\"description\":\"%s\"}";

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
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> SettingsView.show(settings, ToolArguments.text(arguments, "path")))),
                new FunctionTool(prefix + "_change_setting",
                        "Changes one setting of " + plugin + ". Read the settings first for its path. Not for a token, key or"
                                + " password: use " + prefix + "_ask_secret_setting.",
                        schema("\"path\"", PATH.formatted("The path, such as queue.workers."),
                                "\"value\":{\"type\":\"string\",\"description\":\"The new value. A list or a block is JSON."
                                        + " Write null to remove an entry from a block. Leave it out to go back to the default.\"}"),
                        "settings", permission, true,
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> SettingEdits.change(settings, ToolArguments.text(arguments, "path"), arguments.get("value")))),
                new FunctionTool(prefix + "_ask_secret_setting",
                        "Asks the person in the game to type a token, key or password of " + plugin + ", and saves it. You are only"
                                + " told whether it was saved. Never ask for a credential in any other way.",
                        schema("\"path\"", PATH.formatted("The path, such as central_server.token.")),
                        "settings", permission, false,
                        (arguments, caller) -> SettingEdits.ask(plugin, settings, ToolArguments.text(arguments, "path"), caller)));
    }

    private static String schema(String required, String... properties) {
        return "{\"type\":\"object\",\"properties\":{" + String.join(",", properties) + "},\"required\":[" + required + "]}";
    }
}
