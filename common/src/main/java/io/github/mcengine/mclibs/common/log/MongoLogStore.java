package io.github.mcengine.mclibs.common.log;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoBulkWriteException;
import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.InsertManyOptions;
import com.mongodb.client.model.Sorts;
import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Keeps the entries in MongoDB. */
public final class MongoLogStore implements LogStore {

    private static final Bson NEWEST_FIRST = Sorts.descending("occurred_at", "_id");

    private final String uri;
    private final String database;
    private MongoClient client;

    /**
     * @param uri      The address of the database.
     * @param database Its name.
     */
    public MongoLogStore(String uri, String database) {
        this.uri = uri;
        this.database = database;
    }

    /** The driver finds the server again on its own, so one client is enough. */
    private synchronized MongoCollection<Document> collection() {
        boolean isNew = this.client == null;
        if (isNew) {
            this.client = MongoClients.create(this.uri);
        }
        MongoCollection<Document> log = this.client.getDatabase(this.database).getCollection("plugin_log");
        if (isNew) {
            try {
                log.createIndex(Indexes.compoundIndex(Indexes.ascending("plugin", "is_audit"), NEWEST_FIRST));
                log.createIndex(Indexes.compoundIndex(Indexes.ascending("is_audit"), NEWEST_FIRST));
                log.createIndex(Indexes.compoundIndex(Indexes.ascending("player_id"), Indexes.descending("occurred_at")));
                log.createIndex(Indexes.compoundIndex(Indexes.ascending("actor_id"), Indexes.descending("occurred_at")));
            } catch (MongoException e) {
                close();
                throw e;
            }
        }
        return log;
    }

    @Override
    public void record(List<LogEntry> entries) {
        run("store the log", log -> {
            try {
                log.insertMany(entries.stream().map(MongoLogStore::write).toList(), new InsertManyOptions().ordered(false));
            } catch (MongoBulkWriteException e) {
                boolean isTwice = e.getWriteConcernError() == null && e.getWriteErrors().stream()
                        .allMatch(error -> error.getCategory() == ErrorCategory.DUPLICATE_KEY);
                if (!isTwice) {
                    throw e;
                }
            }
            return null;
        });
    }

    private static Document write(LogEntry entry) {
        return new Document("_id", entry.id().toString()).append("plugin", entry.plugin())
                .append("plugin_version", entry.pluginVersion()).append("is_audit", entry.category() == LogCategory.AUDIT)
                .append("event_type", entry.type()).append("category", entry.category().code())
                .append("severity", entry.severity().code()).append("source", entry.source())
                .append("occurred_at", entry.occurredAt()).append("server_id", entry.serverId().toString())
                .append("instance_id", entry.instanceId().toString()).append("player_id", LogCodec.text(entry.playerId()))
                .append("actor_type", entry.actor().type()).append("actor_id", LogCodec.text(entry.actor().id()))
                .append("actor_name", entry.actor().name()).append("correlation_id", LogCodec.text(entry.correlationId()))
                // A list, because older versions of MongoDB allow no dot in the name of a field.
                .append("attributes", entry.attributes().entrySet().stream()
                        .map(attribute -> List.of(attribute.getKey(), attribute.getValue())).toList());
    }

    @Override
    public List<LogEntry> find(LogQuery query) {
        List<Bson> filters = new ArrayList<>(List.of(Filters.eq("is_audit", query.audit()),
                Filters.gte("occurred_at", query.from()), Filters.lt("occurred_at", query.to())));
        filter(filters, "plugin", query.plugin());
        filter(filters, "event_type", query.type());
        filter(filters, "server_id", LogCodec.text(query.serverId()));
        if (query.playerId() != null) {
            String player = query.playerId().toString();
            filters.add(Filters.or(Filters.eq("player_id", player), Filters.eq("actor_id", player)));
        }
        if (query.minSeverity() != null) {
            filters.add(Filters.in("severity", query.minSeverity().andAbove().stream().map(LogSeverity::code).toList()));
        }
        if (query.before() != null) {
            long at = query.before().at();
            // The bound lets the index start at the cursor.
            filters.add(Filters.lte("occurred_at", at));
            filters.add(Filters.or(Filters.lt("occurred_at", at), Filters.lt("_id", query.before().id().toString())));
        }
        return run("read the log", log -> {
            List<LogEntry> entries = new ArrayList<>();
            log.find(Filters.and(filters)).sort(NEWEST_FIRST).limit(query.limit()).forEach(row -> entries.add(read(row)));
            return entries;
        });
    }

    private static void filter(List<Bson> filters, String field, String value) {
        if (value != null) {
            filters.add(Filters.eq(field, value));
        }
    }

    private static LogEntry read(Document row) {
        Map<String, String> attributes = new LinkedHashMap<>();
        for (Object attribute : row.getList("attributes", Object.class)) {
            attributes.put(((List<?>) attribute).get(0).toString(), ((List<?>) attribute).get(1).toString());
        }
        return new LogEntry(id(row, "_id"), row.getString("plugin"), row.getString("plugin_version"), row.getString("event_type"),
                LogCategory.of(row.getString("category")), LogSeverity.of(row.getString("severity")), row.getString("source"),
                row.getLong("occurred_at"), id(row, "server_id"), id(row, "instance_id"), id(row, "player_id"),
                new LogActor(row.getString("actor_type"), id(row, "actor_id"), row.getString("actor_name")),
                id(row, "correlation_id"), attributes);
    }

    private static UUID id(Document row, String field) {
        return LogCodec.id(row.getString(field));
    }

    @Override
    public int prune(boolean audit, long before) {
        return run("delete old entries of the log", log -> {
            List<String> old = new ArrayList<>();
            log.find(Filters.and(Filters.eq("is_audit", audit), Filters.lt("occurred_at", before)))
                    .sort(Sorts.ascending("occurred_at", "_id")).limit(MAX_PRUNE).projection(new Document("_id", 1))
                    .forEach(row -> old.add(row.getString("_id")));
            return old.isEmpty() ? 0 : (int) log.deleteMany(Filters.in("_id", old)).getDeletedCount();
        });
    }

    private <T> T run(String task, Function<MongoCollection<Document>, T> work) {
        try {
            return work.apply(collection());
        } catch (MongoException | IllegalArgumentException e) {
            throw new SettingsStoreException("Could not " + task + ": " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void close() {
        if (this.client != null) {
            this.client.close();
            this.client = null;
        }
    }
}
