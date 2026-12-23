package io.github.mcengine.mclibs.api.access;

import io.github.mcengine.mclibs.api.account.Account;

import java.time.Instant;
import java.util.Objects;

/**
 * The membership type an account holds, which {@code require} rules check.
 *
 * @param account        the account
 * @param membershipType the membership type, such as {@code premium}
 * @param expiresAt      when it stops counting, or {@code null} for never
 */
public record Membership(Account account, String membershipType, Instant expiresAt) {

    /**
     * Validates the record.
     *
     * @throws IllegalArgumentException when the membership type is not valid
     */
    public Membership {
        Objects.requireNonNull(account, "account");
        if (!MembershipTypes.isValid(membershipType)) {
            throw new IllegalArgumentException("Not a membership type: " + membershipType);
        }
    }

    /**
     * @param now the current time
     * @return {@code true} when the membership has no expiry or expires after {@code now}
     */
    public boolean isActive(Instant now) {
        return expiresAt == null || expiresAt.isAfter(now);
    }
}
