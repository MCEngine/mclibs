package io.github.mcengine.mclibs.common.disk;

import io.github.mcengine.mclibs.api.disk.DiskFolder;
import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.StoreKeys;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.Stream;

/**
 * A folder of text files that are not on the disk: they are texts in the local database of the server. Use one
 * object for each folder, because it keeps the texts in memory after the first read.
 */
public final class StoredFolder implements DiskFolder {

    private final LocalStore store;
    private Map<String, String> texts;

    /**
     * Points at the folder.
     *
     * @param store Where its texts are, and nothing else.
     */
    public StoredFolder(LocalStore store) {
        this.store = store;
    }

    @Override
    public List<String> list(String folder) {
        String start = start(folder);
        return below(start).filter(path -> path.indexOf('/', start.length()) < 0).toList();
    }

    @Override
    public List<String> folders(String folder) {
        String start = start(folder);
        return below(start).filter(path -> path.indexOf('/', start.length()) >= 0)
                .map(path -> path.substring(0, path.indexOf('/', start.length()))).distinct().toList();
    }

    @Override
    public Optional<String> read(String path) {
        return Optional.ofNullable(texts().get(clean(path)));
    }

    @Override
    public synchronized void write(String path, String text) {
        Map<String, String> known = texts();
        this.store.write(key(path), text);
        known.put(clean(path), text);
    }

    @Override
    public synchronized void delete(String path) {
        Map<String, String> known = texts();
        this.store.delete(key(path));
        known.remove(clean(path));
    }

    private Stream<String> below(String start) {
        return texts().keySet().stream().filter(path -> path.startsWith(start));
    }

    private synchronized Map<String, String> texts() {
        if (this.texts == null) {
            Map<String, String> read = new ConcurrentSkipListMap<>();
            this.store.read().forEach((key, text) -> read.put(StoreKeys.name(key), text));
            this.texts = read;
        }
        return this.texts;
    }

    private static String start(String folder) {
        String path = clean(folder);
        return path.isEmpty() ? "" : path + '/';
    }

    private static String key(String path) {
        return StoreKeys.of(clean(path));
    }

    private static String clean(String path) {
        List<String> parts = Stream.of(path.replace('\\', '/').split("/"))
                .filter(part -> !part.isEmpty() && !part.equals(".")).toList();
        if (parts.contains("..")) {
            throw new SecurityException("'" + path + "' is outside the folder of the plugin.");
        }
        return String.join("/", parts);
    }
}
