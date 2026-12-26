package io.github.mcengine.mclibs.api.account;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The unique name of an account, which people type to find it. Data is stored
 * under the account's type and UUID, never under its name.
 *
 * <p>A player's name is their Minecraft name in lower case. Every other account,
 * such as a clan or a party, has a chosen name of {@code a-z}, {@code 0-9} and
 * {@code -}. A name is unique within its type.</p>
 */
public final class AccountNames {

    /** The longest name. */
    public static final int MAX_LENGTH = 32;

    private static final Pattern CHOSEN = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private AccountNames() {
    }

    /**
     * Turns what a person typed into the stored name.
     *
     * @param type The account type.
     * @param text What was typed: upper case and spaces are allowed, a space becomes {@code -}.
     * @return The name.
     * @throws IllegalArgumentException When the text is no valid name; the message is written for the person.
     */
    public static String of(String type, String text) {
        String name = searchable(type, text);
        if (name.isEmpty() || name.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A name has 1 to " + MAX_LENGTH + " characters");
        }
        if (!AccountTypes.PLAYER.equals(type) && !CHOSEN.matcher(name).matches()) {
            throw new IllegalArgumentException("A name has only the letters a-z, the numbers 0-9 and single - between them");
        }
        return name;
    }

    /**
     * Turns a part of a name into the form names are stored in, to search with it.
     *
     * @param type The account type.
     * @param text The part; may be empty or null.
     * @return The part in stored form; no check is made.
     */
    public static String searchable(String type, String text) {
        String lower = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        return AccountTypes.PLAYER.equals(type) ? lower : lower.replaceAll("\\s+", "-");
    }
}
