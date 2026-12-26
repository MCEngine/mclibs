package io.github.mcengine.mclibs.api.account;

/**
 * How many pages an account may use.
 *
 * @param inventory  The inventory pages, at least 1.
 * @param enderChest The ender chest pages, at least 1.
 */
public record AccountPages(int inventory, int enderChest) {

    /** Rejects a limit below 1. */
    public AccountPages {
        if (inventory < 1 || enderChest < 1) {
            throw new IllegalArgumentException("A page limit is at least 1");
        }
    }
}
