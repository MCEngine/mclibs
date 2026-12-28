package io.github.mcengine.mclibs.api.log;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One thing that happened. It never holds a chat message, a prompt, a credential, a network address or a place.
 *
 * @param id            Unique, so an entry that is stored twice is there once.
 * @param plugin        The plugin it belongs to.
 * @param pluginVersion The version of the plugin at that time.
 * @param type          What happened, such as {@code pass.level_bought}.
 * @param category      What it is about.
 * @param severity      How important it is.
 * @param source        The part of the plugin that saw it, such as {@code storage}.
 * @param occurredAt    When, in milliseconds since 1970.
 * @param serverId      The game server.
 * @param instanceId    One run of that server, from its start to its stop.
 * @param playerId      The player it happened to, or null.
 * @param actor         Who did it.
 * @param correlationId Shared by everything that one command or one AI tool call caused, or null.
 * @param attributes    The details, in the order they were added.
 */
public record LogEntry(UUID id, String plugin, String pluginVersion, String type, LogCategory category, LogSeverity severity,
                       String source, long occurredAt, UUID serverId, UUID instanceId, UUID playerId, LogActor actor,
                       UUID correlationId, Map<String, String> attributes) {

    /** The most attributes of one entry. */
    public static final int MAX_ATTRIBUTES = 32;
    /** The longest value of an attribute. */
    public static final int MAX_ATTRIBUTE = 500;

    /** Copies the attributes. */
    public LogEntry {
        attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }
}
