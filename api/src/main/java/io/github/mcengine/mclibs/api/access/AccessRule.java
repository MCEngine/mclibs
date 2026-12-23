package io.github.mcengine.mclibs.api.access;

import io.github.mcengine.mclibs.api.account.Account;

import java.util.Objects;

/**
 * One access rule of a place, such as a world or a realm: {@code require} names a membership type,
 * {@code allow} and {@code deny} name one account.
 *
 * @param kind           the kind of rule
 * @param membershipType the membership type of a {@code require} rule, else {@code null}
 * @param account        the account of an {@code allow} or {@code deny} rule, else {@code null}
 */
public record AccessRule(AccessRuleKind kind, String membershipType, Account account) {

    /**
     * Validates that the rule carries exactly the field its kind needs.
     *
     * @throws IllegalArgumentException when it does not
     */
    public AccessRule {
        Objects.requireNonNull(kind, "kind");
        if (kind == AccessRuleKind.REQUIRE) {
            if (!MembershipTypes.isValid(membershipType) || account != null) {
                throw new IllegalArgumentException("A require rule names one valid membership type");
            }
        } else if (account == null || membershipType != null) {
            throw new IllegalArgumentException("An allow or deny rule names one account");
        }
    }

    /**
     * @param membershipType the membership type holders of which may enter
     * @return a {@code require} rule
     */
    public static AccessRule require(String membershipType) {
        return new AccessRule(AccessRuleKind.REQUIRE, membershipType, null);
    }

    /**
     * @param account the account that may always enter
     * @return an {@code allow} rule
     */
    public static AccessRule allow(Account account) {
        return new AccessRule(AccessRuleKind.ALLOW, null, account);
    }

    /**
     * @param account the account that may never enter
     * @return a {@code deny} rule
     */
    public static AccessRule deny(Account account) {
        return new AccessRule(AccessRuleKind.DENY, null, account);
    }

    /**
     * @param other an account
     * @return {@code true} when this is an allow or deny rule for that account
     */
    public boolean names(Account other) {
        return account != null && account.equals(other);
    }

    @Override
    public String toString() {
        return kind.code() + " " + (kind == AccessRuleKind.REQUIRE ? membershipType : account.toString());
    }
}
