package io.github.mcengine.mclibs.common.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Keeps settings on the central server ({@code MCEngine/server-axum}), under {@code /api/mclibs/settings}. */
public final class CentralSettingsStore implements SettingsStore {

    private final CentralHttpClient client;

    /**
     * @param client The client of the central server.
     */
    public CentralSettingsStore(CentralHttpClient client) {
        this.client = client;
    }

    @Override
    public Map<String, String> read(String plugin) {
        return join("read the settings", this.client.read(path(plugin), Map.of(), json -> {
            Map<String, String> settings = new HashMap<>();
            for (JsonElement row : json.getAsJsonObject().getAsJsonArray("settings")) {
                settings.put(row.getAsJsonObject().get("setting").getAsString(),
                        row.getAsJsonObject().get("value").getAsString());
            }
            return settings;
        }));
    }

    @Override
    public void write(String plugin, String path, String json) {
        JsonObject body = new JsonObject();
        body.addProperty("setting", path);
        body.addProperty("value", json);
        join("save a setting", this.client.write("PUT", path(plugin), body));
    }

    @Override
    public void delete(String plugin, String path) {
        JsonObject body = new JsonObject();
        body.addProperty("setting", path);
        join("reset a setting", this.client.write("DELETE", path(plugin), body));
    }

    private static String path(String plugin) {
        return "/api/mclibs/settings/" + plugin;
    }

    private static <T> T join(String task, CompletableFuture<T> answer) {
        try {
            return answer.join();
        } catch (CompletionException e) {
            throw new SettingsStoreException("Could not " + task + ": " + ErrorText.of(e), e);
        }
    }
}
