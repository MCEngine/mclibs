package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An entry before it is recorded. Never put a chat message, a prompt, a credential, a network address, a place or the
 * contents of an item into it.
 */
public final class LogDraft {

    private final String type;
    private final LogCategory category;
    private final Map<String, String> attributes = new LinkedHashMap<>();
    private String source = "plugin";
    private LogSeverity severity = LogSeverity.INFO;
    private UUID playerId;
    private final List<LogDraft> others = new ArrayList<>();

    private LogDraft(String type, LogCategory category) {
        if (!type.matches("[a-z][a-z0-9_.]{0,63}")) {
            throw new IllegalArgumentException("'" + type + "' is no type, such as pass.level_bought.");
        }
        this.type = type;
        this.category = category;
    }

    /**
     * Something a player did.
     *
     * @param type Such as {@code skill.used}: small letters, digits, dots and underscores.
     * @return The draft.
     */
    public static LogDraft activity(String type) {
        return new LogDraft(type, LogCategory.ACTIVITY);
    }

    /**
     * Something the plugin did on its own.
     *
     * @param type Such as {@code plugin.started}.
     * @return The draft.
     */
    public static LogDraft operation(String type) {
        return new LogDraft(type, LogCategory.OPERATION);
    }

    /**
     * Something that may have lost or damaged data. It is an error unless the severity says otherwise.
     *
     * @param type Such as {@code storage.failed}.
     * @return The draft.
     */
    public static LogDraft integrity(String type) {
        return new LogDraft(type, LogCategory.INTEGRITY).severity(LogSeverity.ERROR);
    }

    /**
     * A change of stored data, for the audit log.
     *
     * @param type Such as {@code pass.points_added}.
     * @return The draft.
     */
    public static LogDraft audit(String type) {
        return new LogDraft(type, LogCategory.AUDIT);
    }

    /**
     * @param value How important it is.
     * @return This draft.
     */
    public LogDraft severity(LogSeverity value) {
        this.severity = value;
        return this;
    }

    /**
     * @param value The part of the plugin that saw it, at most 32 characters.
     * @return This draft.
     */
    public LogDraft source(String value) {
        this.source = value;
        return this;
    }

    /**
     * @param id The player it happened to.
     * @return This draft.
     */
    public LogDraft player(UUID id) {
        this.playerId = id;
        return this;
    }

    /**
     * Names the account it happened to: a player as the player of the entry, any other account as attributes.
     *
     * @param type The account type.
     * @param id   The account id.
     * @return This draft.
     */
    public LogDraft account(String type, UUID id) {
        return "player".equalsIgnoreCase(type) ? player(id) : with("account_type", type).with("account_id", id);
    }

    /**
     * Names the account it happened to, as {@link #account(String, UUID)} does.
     *
     * @param account The account.
     * @return This draft.
     */
    public LogDraft account(Account account) {
        return account(account.type(), account.uuid());
    }

    /**
     * Adds a detail. A value that is too long is cut, and one that is null is left out.
     *
     * @param name  The name, such as {@code amount}.
     * @param value The value.
     * @return This draft.
     */
    public LogDraft with(String name, Object value) {
        if (value != null && this.attributes.size() < LogEntry.MAX_ATTRIBUTES) {
            this.attributes.put(name, cut(value.toString().replaceAll("\\p{Cntrl}", " ")));
        }
        return this;
    }

    /**
     * Adds an entry of its own for something that happened in the same step, such as to a second player.
     *
     * @param other The other entry.
     * @return This draft.
     */
    public LogDraft also(LogDraft other) {
        this.others.add(other);
        return this;
    }

    /** {@return this draft and those added to it} */
    List<LogDraft> all() {
        List<LogDraft> all = new ArrayList<>(List.of(this));
        this.others.forEach(other -> all.addAll(other.all()));
        return all;
    }

    private static String cut(String text) {
        if (text.length() <= LogEntry.MAX_ATTRIBUTE) {
            return text;
        }
        // Half of a sign outside the basic plane is no text, and a database refuses it.
        boolean splits = Character.isHighSurrogate(text.charAt(LogEntry.MAX_ATTRIBUTE - 1));
        return text.substring(0, LogEntry.MAX_ATTRIBUTE - (splits ? 1 : 0));
    }

    /** Adds a detail unless the draft has one of that name. */
    LogDraft withDefault(String name, Object value) {
        return this.attributes.containsKey(name) ? this : with(name, value);
    }

    LogEntry finish(LogOrigin origin, long now) {
        LogContext context = LogContext.current();
        return new LogEntry(UUID.randomUUID(), origin.plugin(), origin.pluginVersion(), this.type, this.category, this.severity,
                this.source, now, origin.serverId(), origin.instanceId(), this.playerId, context.actor(), context.correlationId(),
                this.attributes);
    }
}
