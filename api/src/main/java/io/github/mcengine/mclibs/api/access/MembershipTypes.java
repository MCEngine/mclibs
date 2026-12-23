package io.github.mcengine.mclibs.api.access;

import java.util.regex.Pattern;

/**
 * The shape of a membership type, such as {@code premium}: the same rule the
 * central server checks.
 */
public final class MembershipTypes {

    private static final Pattern PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,49}$");

    private MembershipTypes() {
    }

    /**
     * @param type a candidate membership type
     * @return {@code true} for lower-case snake_case of 1 to 50 characters starting with a letter
     */
    public static boolean isValid(String type) {
        return type != null && PATTERN.matcher(type).matches();
    }
}
