package io.github.mcengine.mclibs.api.access;

/**
 * Why an account may or may not enter a place, with the central server's codes.
 */
public enum AccessOutcome {

    /** It has no {@code require} rule. */
    OPEN(true, "open"),

    /** An {@code allow} rule names the account. */
    ALLOWED(true, "allowed"),

    /** The account holds a required membership type. */
    MEMBERSHIP(true, "membership"),

    /** It is closed. */
    CLOSED(false, "closed"),

    /** A {@code deny} rule names the account. */
    DENIED(false, "denied"),

    /** The account holds none of the required membership types. */
    MEMBERSHIP_REQUIRED(false, "membership_required");

    private final boolean allowed;
    private final String code;

    AccessOutcome(boolean allowed, String code) {
        this.allowed = allowed;
        this.code = code;
    }

    /** @return {@code true} when the account may enter */
    public boolean allowed() {
        return allowed;
    }

    /** @return the code: the server's {@code via} when allowed, its {@code reason} otherwise */
    public String code() {
        return code;
    }

    /**
     * @param code a {@code via} or {@code reason} code
     * @return the outcome, or {@code null} when the code is unknown
     */
    public static AccessOutcome fromCode(String code) {
        for (AccessOutcome outcome : values()) {
            if (outcome.code.equals(code)) {
                return outcome;
            }
        }
        return null;
    }
}
