package io.github.mcengine.mclibs.api.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Inventories and ender chests of accounts: a clan, a guild, a party or a
 * player. MCMultiverse and MCRealm register it with Bukkit's services manager,
 * one of them at a time, so a plugin that gives its accounts storage needs
 * neither of them to compile.
 *
 * <p>Items are stored under the account's type and UUID. The unique name is
 * only for finding the account.</p>
 *
 * <p>No function blocks and each may be called from any thread. A future
 * completes on a storage or server thread, and fails when the storage cannot
 * be reached.</p>
 */
public interface AccountInventories {

    // ---- names -----------------------------------------------------------

    /**
     * Finds an account by its unique name.
     *
     * @param type The account type.
     * @param name The name as a person typed it.
     * @return The account, or empty. Fails with {@link IllegalArgumentException} for a text that is no name.
     */
    CompletableFuture<Optional<Account>> findAccountByName(String type, String name);

    /**
     * Searches accounts by a part of their name.
     *
     * @param type  The account type.
     * @param text  A part of the name; empty finds every account of the type that has a name.
     * @param limit The most results, 1 to 100.
     * @return The accounts, by name.
     */
    CompletableFuture<List<NamedAccount>> searchAccounts(String type, String text, int limit);

    /**
     * Reads an account's name.
     *
     * @param account The account.
     * @return The name, or empty when it has none.
     */
    CompletableFuture<Optional<String>> accountName(Account account);

    /**
     * Gives an account its unique name, creating the account when it is missing.
     * Players get theirs when they join; do not set it for them.
     *
     * @param account The account.
     * @param name    The name, see {@link AccountNames#of}, or {@code null} to take the name away.
     * @return The stored name, {@code null} when it was taken away. Fails with {@link AccountNameTakenException}
     *         when another account of the type has it, and with {@link IllegalArgumentException} when it is not valid.
     */
    CompletableFuture<String> setAccountName(Account account, String name);

    // ---- pages -----------------------------------------------------------

    /**
     * Reads how many pages an account may use.
     *
     * @param account The account.
     * @return The limits, or empty when the account does not exist.
     */
    CompletableFuture<Optional<AccountPages>> accountPages(Account account);

    /**
     * Sets how many pages an account may use, creating it when it is missing.
     * A lower limit deletes no page.
     *
     * @param account The account.
     * @param pages   The limits.
     * @return The stored limits.
     */
    CompletableFuture<AccountPages> setAccountPages(Account account, AccountPages pages);

    /**
     * Shows an inventory page of an account to an online player. Every viewer of
     * one page sees the same live items. The player is told why it did not open.
     *
     * @param viewer  The player's UUID.
     * @param account The account, not a player: a player's own inventory is what they carry.
     * @param page    The page, from 1.
     * @return True when it opened.
     */
    CompletableFuture<Boolean> openInventory(UUID viewer, Account account, int page);

    /**
     * Shows an ender chest page of an account to an online player, as {@link #openInventory} does.
     *
     * @param viewer  The player's UUID.
     * @param account The account.
     * @param page    The page, from 1.
     * @return True when it opened.
     */
    CompletableFuture<Boolean> openEnderChest(UUID viewer, Account account, int page);

    // ---- deleting --------------------------------------------------------

    /**
     * Deletes an account's items, page limits, membership and name, for example
     * of a clan that was closed or a player who was banned. The items are gone.
     *
     * @param account The account.
     * @return Completes when it is deleted. Fails, with nothing deleted, while the account is in use: the player is
     *         online, or another server has a page open.
     */
    CompletableFuture<Void> deleteAccount(Account account);

    /**
     * Deletes an account as {@link #deleteAccount(Account)} does, and gives its
     * items to an online player: into their inventory pages, then their ender
     * chest pages. What does not fit drops where they stand.
     *
     * @param account The account.
     * @param heir    The UUID of the player who gets the items.
     * @return True when the account is deleted. False when it still has items the heir cannot get where they are now,
     *         which happens when items are stored per realm: ask again when they are somewhere else. Fails, with nothing
     *         changed, while the heir is not online or the account is in use.
     */
    CompletableFuture<Boolean> deleteAccount(Account account, UUID heir);
}
