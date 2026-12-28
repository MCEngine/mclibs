package io.github.mcengine.mclibs.api.log;

import java.util.Objects;
import java.util.UUID;

/**
 * Who did something.
 *
 * @param type Such as {@code player}, {@code console}, {@code ai} or {@code server}, at most 16 characters.
 * @param id   The player, for a player or for the AI that works for one; otherwise null.
 * @param name The name at that time, or null.
 */
public record LogActor(String type, UUID id, String name) {

    /** The plugin on its own, as in a timer. */
    public static final LogActor SERVER = new LogActor("server", null, null);
    /** Whoever types in the console. */
    public static final LogActor CONSOLE = new LogActor("console", null, null);

    private static final int MAX_NAME = 64;

    /** Cuts a name that is too long. */
    public LogActor {
        Objects.requireNonNull(type, "type");
        name = name == null || name.length() <= MAX_NAME ? name : name.substring(0, MAX_NAME);
    }

    /**
     * @param id   The player.
     * @param name The player's name, or null when it is not known.
     * @return The player.
     */
    public static LogActor player(UUID id, String name) {
        return new LogActor("player", id, name);
    }

    /**
     * @param player The player the AI works for; null for the server.
     * @return The AI.
     */
    public static LogActor ai(UUID player) {
        return new LogActor("ai", player, null);
    }
}
