package io.github.mcengine.mclibs.common.log;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionException;

/** Keeps the entries on the central server, from its version 1.8.0 on. */
public final class CentralLogStore implements LogStore {

    /** The server read the entries and does not accept them. */
    private static final Set<Integer> REFUSED = Set.of(400, 413, 422);
    private static final int NOT_FOUND = 404;

    private final CentralHttpClient client;

    /**
     * @param client Calls the server.
     */
    public CentralLogStore(CentralHttpClient client) {
        this.client = client;
    }

    @Override
    public void record(List<LogEntry> entries) {
        post("record", LogCodec.batch(entries));
    }

    @Override
    public List<LogEntry> find(LogQuery query) {
        JsonObject body = new JsonObject();
        body.addProperty("audit", query.audit());
        body.addProperty("from", query.from());
        body.addProperty("to", query.to());
        body.addProperty("plugin", query.plugin());
        body.addProperty("event_type", query.type());
        body.addProperty("player_id", LogCodec.text(query.playerId()));
        body.addProperty("server_id", LogCodec.text(query.serverId()));
        body.addProperty("min_severity", query.minSeverity() == null ? null : query.minSeverity().code());
        if (query.before() != null) {
            JsonObject before = new JsonObject();
            before.addProperty("at", query.before().at());
            before.addProperty("id", query.before().id().toString());
            body.add("before", before);
        }
        body.addProperty("limit", query.limit());
        List<LogEntry> entries = new ArrayList<>();
        for (JsonElement row : post("entries", body).getAsJsonArray("entries")) {
            entries.add(LogCodec.read(row.getAsJsonObject()));
        }
        return entries;
    }

    @Override
    public int prune(boolean audit, long before) {
        JsonObject body = new JsonObject();
        body.addProperty("audit", audit);
        body.addProperty("before", before);
        body.addProperty("limit", MAX_PRUNE);
        return post("prune", body).get("deleted").getAsInt();
    }

    private JsonObject post(String action, JsonObject body) {
        String path = "/api/mclibs/log/" + action;
        HttpResponse<String> response;
        try {
            response = this.client.send("POST", path, body).join();
        } catch (CompletionException e) {
            throw new SettingsStoreException("The central server did not answer: " + ErrorText.of(e), e);
        }
        int status = response.statusCode();
        if (status / 100 == 2) {
            return JsonParser.parseString(response.body()).getAsJsonObject();
        }
        String message = "POST " + path + " failed with status " + status
                + (status == NOT_FOUND ? ". The log needs server-axum 1.8.0 or newer" : "");
        if (REFUSED.contains(status)) {
            throw new LogRefusedException(message, null);
        }
        throw new SettingsStoreException(message, null);
    }
}
