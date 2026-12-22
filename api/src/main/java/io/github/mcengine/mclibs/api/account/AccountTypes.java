package io.github.mcengine.mclibs.api.account;

import java.util.regex.Pattern;

/**
 * The account types plugins agree on, and the format any type must have.
 *
 * <p>The set of types is open: a plugin may add its own, such as {@code clan}.</p>
 */
public final class AccountTypes {

    /** A player, identified by their Minecraft UUID. */
    public static final String PLAYER = "player";

    /** The server itself, such as the console or a background agent. */
    public static final String SERVER = "server";

    /** The longest type the shared {@code accounts} table stores. */
    public static final int MAX_LENGTH = 50;

    private static final Pattern TYPE = Pattern.compile("[a-z][a-z0-9_]{0," + (MAX_LENGTH - 1) + "}");

    private AccountTypes() {
    }

    /**
     * Checks a type's format.
     *
     * @param type The type; may be null.
     * @return True for lower-case snake_case that starts with a letter and fits the column.
     */
    public static boolean isValid(String type) {
        return type != null && TYPE.matcher(type).matches();
    }
}
