package io.github.mcengine.mclibs.api.agent;

import io.github.mcengine.mclibs.api.account.AccountTypes;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * The account an AI request or tool call is made for.
 *
 * @param accountType The account type, such as {@code player} or {@code server}; may be null.
 * @param accountUuid The identifier within that type; may be null.
 */
public record ToolCaller(String accountType, String accountUuid) {

    /** The server itself: the console and every background agent. */
    public static final ToolCaller SERVER = new ToolCaller(AccountTypes.SERVER,
            UUID.nameUUIDFromBytes("mcagents:server".getBytes(StandardCharsets.UTF_8)).toString());

    /**
     * Gets the caller of a player.
     *
     * @param playerUuid The player's UUID.
     * @return The caller.
     */
    public static ToolCaller player(UUID playerUuid) {
        return new ToolCaller(AccountTypes.PLAYER, playerUuid.toString());
    }

    /** {@return whether the caller is a player} */
    public boolean isPlayer() {
        return AccountTypes.PLAYER.equalsIgnoreCase(this.accountType);
    }

    /** {@return whether the caller is the server} */
    public boolean isServer() {
        return AccountTypes.SERVER.equalsIgnoreCase(this.accountType);
    }

    /** {@return the player's UUID, empty unless the caller is a player with a well-formed one} */
    public Optional<UUID> playerUuid() {
        if (!isPlayer() || this.accountUuid == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(this.accountUuid.trim()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
