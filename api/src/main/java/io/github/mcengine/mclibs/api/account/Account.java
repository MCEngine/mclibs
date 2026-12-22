package io.github.mcengine.mclibs.api.account;

import java.util.Objects;
import java.util.UUID;

/**
 * The key of an account: what owns data in the shared {@code accounts} table.
 *
 * @param type The account type, see {@link AccountTypes}.
 * @param uuid The identifier within that type.
 */
public record Account(String type, UUID uuid) {

    /** Rejects a key the shared table could not store. */
    public Account {
        Objects.requireNonNull(uuid, "uuid");
        if (!AccountTypes.isValid(type)) {
            throw new IllegalArgumentException("account type must be lower-case snake_case starting with a letter, "
                    + "at most " + AccountTypes.MAX_LENGTH + " characters");
        }
    }

    /**
     * Gets a player's account.
     *
     * @param playerUuid The player's UUID.
     * @return The account.
     */
    public static Account player(UUID playerUuid) {
        return new Account(AccountTypes.PLAYER, playerUuid);
    }

    /** {@return the key as {@code type:uuid}} */
    @Override
    public String toString() {
        return this.type + ":" + this.uuid;
    }
}
