package io.github.mcengine.mclibs.common.log;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Writes entries as JSON, for the central server and for the disk, and reads them. */
final class LogCodec {

    private LogCodec() {
    }

    /** The entries come from one run of one server, so both ids are there once. */
    static JsonObject batch(List<LogEntry> entries) {
        JsonObject batch = new JsonObject();
        batch.addProperty("server_id", entries.getFirst().serverId().toString());
        batch.addProperty("instance_id", entries.getFirst().instanceId().toString());
        JsonArray rows = new JsonArray();
        entries.forEach(entry -> rows.add(write(entry)));
        batch.add("entries", rows);
        return batch;
    }

    static List<LogEntry> readBatch(String text) {
        JsonObject batch = JsonParser.parseString(text).getAsJsonObject();
        List<LogEntry> entries = new ArrayList<>();
        for (JsonElement element : batch.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            row.add("server_id", batch.get("server_id"));
            row.add("instance_id", batch.get("instance_id"));
            entries.add(read(row));
        }
        return entries;
    }

    private static JsonObject write(LogEntry entry) {
        JsonObject row = new JsonObject();
        row.addProperty("id", entry.id().toString());
        row.addProperty("plugin", entry.plugin());
        row.addProperty("plugin_version", entry.pluginVersion());
        row.addProperty("event_type", entry.type());
        row.addProperty("category", entry.category().code());
        row.addProperty("severity", entry.severity().code());
        row.addProperty("source", entry.source());
        row.addProperty("occurred_at", entry.occurredAt());
        row.addProperty("player_id", text(entry.playerId()));
        row.addProperty("actor_type", entry.actor().type());
        row.addProperty("actor_id", text(entry.actor().id()));
        row.addProperty("actor_name", entry.actor().name());
        row.addProperty("correlation_id", text(entry.correlationId()));
        row.add("attributes", JsonParser.parseString(attributes(entry.attributes())));
        return row;
    }

    static LogEntry read(JsonObject row) {
        return new LogEntry(id(row, "id"), text(row, "plugin"), text(row, "plugin_version"), text(row, "event_type"),
                LogCategory.of(text(row, "category")), LogSeverity.of(text(row, "severity")), text(row, "source"),
                row.get("occurred_at").getAsLong(), id(row, "server_id"), id(row, "instance_id"), id(row, "player_id"),
                new LogActor(text(row, "actor_type"), id(row, "actor_id"), text(row, "actor_name")), id(row, "correlation_id"),
                attributes(row.getAsJsonObject("attributes")));
    }

    static String attributes(Map<String, String> attributes) {
        JsonObject json = new JsonObject();
        attributes.forEach(json::addProperty);
        return json.toString();
    }

    static Map<String, String> attributes(JsonObject json) {
        Map<String, String> attributes = new LinkedHashMap<>();
        json.entrySet().forEach(entry -> attributes.put(entry.getKey(), entry.getValue().getAsString()));
        return attributes;
    }

    static String text(UUID id) {
        return id == null ? null : id.toString();
    }

    static UUID id(String text) {
        return text == null ? null : UUID.fromString(text);
    }

    private static UUID id(JsonObject row, String name) {
        return id(text(row, name));
    }

    private static String text(JsonObject row, String name) {
        JsonElement value = row.get(name);
        return value == null || value.isJsonNull() ? null : value.getAsString();
    }
}
