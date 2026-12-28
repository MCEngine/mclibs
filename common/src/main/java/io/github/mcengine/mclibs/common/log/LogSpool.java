package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.settings.LocalStore;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

/** Keeps batches on the disk of this server while the database is away. Only the thread that writes the log uses it. */
final class LogSpool {

    private static final String WAITING = "log.waiting.";
    private static final String REFUSED = "log.refused.";
    /** The most refused batches that are kept for a person to look at. */
    static final int MAX_REFUSED = 20;

    /**
     * A batch on the disk.
     *
     * @param key     Its key.
     * @param entries What is in it.
     */
    record Kept(String key, List<LogEntry> entries) {
    }

    private final LocalStore local;
    private final int maxEntries;
    /** How many entries each waiting batch has, the oldest batch first. */
    private final NavigableMap<String, Integer> waiting = new TreeMap<>();
    /** So a database that stays away does not cause a read of the disk each time. */
    private Kept oldest;
    private int refused;
    private long next;

    LogSpool(LocalStore local, int maxEntries) {
        this.local = local;
        this.maxEntries = maxEntries;
        new TreeMap<>(local.read()).forEach((key, text) -> {
            if (key.startsWith(WAITING)) {
                this.next = Long.parseLong(key.substring(WAITING.length())) + 1;
                try {
                    this.waiting.put(key, LogCodec.readBatch(text).size());
                } catch (RuntimeException e) {
                    // It cannot be read, so it stays where a person can look at it.
                    this.refused++;
                }
            } else if (key.startsWith(REFUSED)) {
                this.refused++;
            }
        });
    }

    int entries() {
        return this.waiting.values().stream().mapToInt(Integer::intValue).sum();
    }

    boolean hasRoom() {
        return entries() < this.maxEntries;
    }

    void keep(List<LogEntry> entries) {
        // Keys are read in the order of their letters.
        String key = WAITING + String.format(Locale.ROOT, "%012d", this.next);
        this.local.write(key, LogCodec.batch(entries).toString());
        this.next++;
        this.waiting.put(key, entries.size());
    }

    Optional<Kept> oldest() {
        if (this.waiting.isEmpty()) {
            return Optional.empty();
        }
        String key = this.waiting.firstKey();
        if (this.oldest == null || !this.oldest.key().equals(key)) {
            this.oldest = new Kept(key, LogCodec.readBatch(this.local.read().get(key)));
        }
        return Optional.of(this.oldest);
    }

    /** {@return every waiting batch, the oldest first} */
    List<Kept> all() {
        if (this.waiting.isEmpty()) {
            return List.of();
        }
        Map<String, String> texts = this.local.read();
        return this.waiting.keySet().stream().map(key -> new Kept(key, LogCodec.readBatch(texts.get(key)))).toList();
    }

    void remove(Kept kept) {
        this.local.delete(kept.key());
        this.waiting.remove(kept.key());
    }

    /**
     * Keeps a batch that the database will never take, for a person to look at.
     *
     * @return Whether there was room.
     */
    boolean putAside(List<LogEntry> entries) {
        if (this.refused >= MAX_REFUSED) {
            return false;
        }
        this.local.write(REFUSED + entries.getFirst().id(), LogCodec.batch(entries).toString());
        this.refused++;
        return true;
    }
}
