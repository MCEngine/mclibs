package io.github.mcengine.mclibs.api.account;

import java.util.Optional;
import java.util.UUID;

/**
 * The separate part of the server a player plays in, such as a realm of MCRealm. A plugin that keeps progress of a
 * player keeps it per scope. MCRealm registers it with Bukkit's services manager; without one every world shares
 * everything.
 */
public interface PlayerScopes {

    /**
     * Reads the scope from memory, on any thread.
     *
     * @param playerUuid The player.
     * @return The id of the scope the player is in; empty when it is not known, such as for an offline player.
     */
    Optional<UUID> scopeOf(UUID playerUuid);
}
