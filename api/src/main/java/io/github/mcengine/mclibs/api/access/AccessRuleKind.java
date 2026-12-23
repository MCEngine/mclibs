package io.github.mcengine.mclibs.api.access;

/**
 * The kind of one place access rule.
 */
public enum AccessRuleKind {

    /** Holders of a membership type may enter. */
    REQUIRE("require"),

    /** One account may enter, whatever the membership rules say. */
    ALLOW("allow"),

    /** One account may never enter. */
    DENY("deny");

    private final String code;

    AccessRuleKind(String code) {
        this.code = code;
    }

    /** @return the stored code: {@code require}, {@code allow} or {@code deny} */
    public String code() {
        return code;
    }

    /**
     * @param code a stored code, in any case
     * @return the kind, or {@code null} when the code is unknown
     */
    public static AccessRuleKind fromCode(String code) {
        for (AccessRuleKind kind : values()) {
            if (kind.code.equalsIgnoreCase(code)) {
                return kind;
            }
        }
        return null;
    }
}
