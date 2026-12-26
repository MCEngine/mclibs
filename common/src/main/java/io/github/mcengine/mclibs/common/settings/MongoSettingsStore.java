package io.github.mcengine.mclibs.common.settings;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Keeps settings in MongoDB, one document for each. */
public final class MongoSettingsStore implements SettingsStore {

    private final String uri;
    private final String database;

    /**
     * @param uri      The connection string.
     * @param database The database name.
     */
    public MongoSettingsStore(String uri, String database) {
        this.uri = uri;
        this.database = database;
    }

    @Override
    public Map<String, String> read(String plugin) {
        return run("read the settings", settings -> {
            Map<String, String> found = new HashMap<>();
            for (Document row : settings.find(Filters.eq("plugin", plugin))) {
                found.put(row.getString("setting"), row.getString("value"));
            }
            return found;
        });
    }

    @Override
    public void write(String plugin, String path, String json) {
        run("save a setting", settings -> {
            String id = plugin + ':' + path;
            settings.replaceOne(Filters.eq("_id", id), new Document("_id", id).append("plugin", plugin)
                    .append("setting", path).append("value", json), new ReplaceOptions().upsert(true));
            // Last, so a failure in between loses nothing: a value below only wins until it is gone.
            return settings.deleteMany(below(plugin, path));
        });
    }

    @Override
    public void delete(String plugin, String path) {
        run("reset a setting", settings -> settings.deleteMany(Filters.or(
                Filters.eq("_id", plugin + ':' + path), below(plugin, path))));
    }

    private static Bson below(String plugin, String path) {
        return Filters.and(Filters.eq("plugin", plugin), Filters.regex("setting", "^" + Pattern.quote(path + '.')));
    }

    private <T> T run(String task, Function<MongoCollection<Document>, T> work) {
        try (MongoClient client = MongoClients.create(this.uri)) {
            return work.apply(client.getDatabase(this.database).getCollection("plugin_settings"));
        } catch (MongoException | IllegalArgumentException e) {
            throw new SettingsStoreException("Could not " + task + ": " + e.getMessage(), e);
        }
    }
}
