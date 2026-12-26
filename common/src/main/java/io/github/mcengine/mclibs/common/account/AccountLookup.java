package io.github.mcengine.mclibs.common.account;

import io.github.mcengine.mclibs.api.access.AccessRule;
import io.github.mcengine.mclibs.api.access.AccessRuleKind;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.account.AccountTypes;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** Turns the names people type into accounts, and accounts into texts people can read. */
public final class AccountLookup {

    private final AccountInventories accounts;

    /**
     * @param accounts Knows the names.
     */
    public AccountLookup(AccountInventories accounts) {
        this.accounts = accounts;
    }

    /**
     * Finds an account.
     *
     * @param type The account type as typed.
     * @param name The unique name as typed.
     * @return The account. Fails with {@link IllegalArgumentException}, with a message for the person, when there is none.
     */
    public CompletableFuture<Account> find(String type, String name) {
        String kind = type.toLowerCase(Locale.ROOT);
        if (!AccountTypes.isValid(kind)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("'" + type + "' is no account type. Use one like player or clan."));
        }
        return this.accounts.findAccountByName(kind, name).thenApply(found -> found.orElseThrow(() -> new IllegalArgumentException(
                "There is no " + kind + " with the name '" + name + "'."
                        + (kind.equals(AccountTypes.PLAYER) ? " A player is known after joining once." : ""))));
    }

    /**
     * Finds a player who joined before, also one who is offline.
     *
     * @param name The player's name.
     * @return The account, as {@link #find} finds it.
     */
    public CompletableFuture<Account> player(String name) {
        return find(AccountTypes.PLAYER, name);
    }

    /**
     * Describes an account.
     *
     * @param account The account.
     * @return Its type and name, or its type and id when it has no name.
     */
    public CompletableFuture<String> describe(Account account) {
        return this.accounts.accountName(account).thenApply(name -> account.type() + " " + name.orElse(account.uuid().toString()));
    }

    /**
     * Describes access rules.
     *
     * @param rules The rules.
     * @return One line, such as {@code require premium, deny player steve}.
     */
    public CompletableFuture<String> describe(List<AccessRule> rules) {
        List<CompletableFuture<String>> texts = rules.stream().map(rule -> rule.kind() == AccessRuleKind.REQUIRE
                ? CompletableFuture.completedFuture(rule.toString())
                : describe(rule.account()).thenApply(account -> rule.kind().code() + " " + account)).toList();
        return CompletableFuture.allOf(texts.toArray(CompletableFuture[]::new))
                .thenApply(done -> texts.stream().map(CompletableFuture::join).collect(Collectors.joining(", ")));
    }
}
