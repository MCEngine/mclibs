package io.github.mcengine.mclibs.api.account;

import java.util.Objects;

/**
 * An account with its unique name.
 *
 * @param account The account.
 * @param name    Its name, see {@link AccountNames}.
 */
public record NamedAccount(Account account, String name) {

    /** Rejects a missing part. */
    public NamedAccount {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(name, "name");
    }
}
