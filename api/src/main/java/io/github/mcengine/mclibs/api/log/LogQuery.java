package io.github.mcengine.mclibs.api.log;

import java.util.UUID;

/**
 * Which entries to read. A filter that is null lets everything through.
 *
 * @param audit       Whether the audit log is read, instead of the event log.
 * @param from        The start, in milliseconds since 1970.
 * @param to          The end, which is not part of it.
 * @param plugin      Only this plugin.
 * @param type        Only this type.
 * @param playerId    Only what this player did, or what happened to this player.
 * @param serverId    Only this game server.
 * @param minSeverity Only this severity and above.
 * @param before      Only what comes after this entry in the answer, for the next page.
 * @param limit       The most entries, 1 to {@value #MAX_ENTRIES}.
 */
public record LogQuery(boolean audit, long from, long to, String plugin, String type, UUID playerId, UUID serverId,
                       LogSeverity minSeverity, Cursor before, int limit) {

    /** The most entries of one answer. */
    public static final int MAX_ENTRIES = 500;

    /**
     * Where a page ended.
     *
     * @param at When the last entry happened.
     * @param id The id of the last entry.
     */
    public record Cursor(long at, UUID id) {

        /**
         * @param last The last entry of a page.
         * @return Where that page ended.
         */
        public static Cursor after(LogEntry last) {
            return new Cursor(last.occurredAt(), last.id());
        }
    }

    /** Checks the limit. */
    public LogQuery {
        if (limit < 1 || limit > MAX_ENTRIES) {
            throw new IllegalArgumentException("A query reads 1 to " + MAX_ENTRIES + " entries.");
        }
    }

    /**
     * Reads everything one plugin has in a range of time.
     *
     * @param plugin The plugin; null for every plugin.
     * @param audit  Whether the audit log is read.
     * @param from   The start, in milliseconds since 1970.
     * @param to     The end, which is not part of it.
     * @param limit  The most entries.
     * @return The query.
     */
    public static LogQuery of(String plugin, boolean audit, long from, long to, int limit) {
        return new LogQuery(audit, from, to, plugin, null, null, null, null, null, limit);
    }
}
