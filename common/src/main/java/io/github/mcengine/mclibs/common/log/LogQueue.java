package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Holds the entries of every plugin until they are stored. When it is full, the least important ones are dropped and counted. */
public final class LogQueue {

    private final int capacity;
    private final Deque<LogEntry> entries = new ArrayDeque<>();
    private final Map<String, Integer> droppedTypes = new TreeMap<>();
    private final Map<String, Set<String>> types = new TreeMap<>();
    private long recorded;
    private long dropped;

    /**
     * @param capacity The most entries. A tenth more has room for what must not be lost.
     */
    public LogQueue(int capacity) {
        this.capacity = capacity;
    }

    /**
     * Adds an entry, or drops it when there is no room.
     *
     * @param entry The entry.
     */
    public synchronized void add(LogEntry entry) {
        this.recorded++;
        this.types.computeIfAbsent(entry.plugin(), plugin -> new TreeSet<>()).add(entry.type());
        if (this.entries.size() < (matters(entry) ? this.capacity + this.capacity / 10 : this.capacity)) {
            this.entries.add(entry);
        } else {
            drop(List.of(entry));
        }
    }

    private static boolean matters(LogEntry entry) {
        return entry.category() == LogCategory.AUDIT || entry.category() == LogCategory.INTEGRITY
                || entry.severity().compareTo(LogSeverity.ERROR) >= 0;
    }

    /** Counts entries that are lost. */
    synchronized void drop(List<LogEntry> lost) {
        this.dropped += lost.size();
        lost.forEach(entry -> this.droppedTypes.merge(entry.type(), 1, Integer::sum));
    }

    /** {@return the oldest entries, at most as many as one batch holds} */
    synchronized List<LogEntry> take() {
        List<LogEntry> taken = new ArrayList<>();
        while (!this.entries.isEmpty() && taken.size() < LogStore.MAX_BATCH) {
            taken.add(this.entries.poll());
        }
        return taken;
    }

    /** {@return how many entries of each type were dropped since the last call} */
    public synchronized Map<String, Integer> takeDropped() {
        Map<String, Integer> lost = Map.copyOf(this.droppedTypes);
        this.droppedTypes.clear();
        return lost;
    }

    /**
     * @param plugin A plugin; null for all.
     * @return The types it recorded since the server started.
     */
    public synchronized List<String> types(String plugin) {
        return this.types.entrySet().stream().filter(entry -> plugin == null || entry.getKey().equals(plugin))
                .flatMap(entry -> entry.getValue().stream()).distinct().sorted().toList();
    }

    synchronized int size() {
        return this.entries.size();
    }

    synchronized long recorded() {
        return this.recorded;
    }

    synchronized long dropped() {
        return this.dropped;
    }
}
