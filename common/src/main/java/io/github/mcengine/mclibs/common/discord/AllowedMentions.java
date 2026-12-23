package io.github.mcengine.mclibs.common.discord;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Which mentions Discord is permitted to resolve in a message this library sends.
 *
 * <p>Discord's default is to resolve every mention the message text happens to
 * contain, which is how a relayed player message accidentally pings
 * {@code @everyone}. This library therefore sets {@code allowed_mentions}
 * explicitly on every request, and {@link #none()} is the default: callers opt
 * in to mentions deliberately, per message.
 *
 * @param parse the mention kinds Discord may resolve; an empty set means none
 */
public record AllowedMentions(Set<Kind> parse) {

    /** Shared instance permitting no mentions at all. */
    private static final AllowedMentions NONE = new AllowedMentions(EnumSet.noneOf(Kind.class));

    /**
     * A category of mention Discord can be asked to resolve.
     */
    public enum Kind {

        /** Mentions of {@code @everyone} and {@code @here}. */
        EVERYONE("everyone"),

        /** Mentions of individual users. */
        USERS("users"),

        /** Mentions of roles. */
        ROLES("roles");

        /** The token Discord's API expects inside the {@code parse} array. */
        private final String wireName;

        /**
         * Creates a kind bound to its Discord wire token.
         *
         * @param wireName the token Discord expects in the {@code parse} array
         */
        Kind(String wireName) {
            this.wireName = wireName;
        }

        /**
         * Returns the token Discord expects for this kind.
         *
         * @return the wire token, for example {@code "everyone"}
         */
        public String wireName() {
            return wireName;
        }
    }

    /**
     * Validates and defensively copies the component.
     *
     * @throws NullPointerException if {@code parse} is {@code null} or contains
     *                              {@code null}
     */
    public AllowedMentions {
        Objects.requireNonNull(parse, "parse");
        parse = parse.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(parse));
    }

    /**
     * Returns the permission set that resolves no mentions.
     *
     * <p>This is the default for every message, and the right choice for any
     * text a player wrote.
     *
     * @return a shared instance whose {@link #parse()} set is empty
     */
    public static AllowedMentions none() {
        return NONE;
    }

    /**
     * Returns a permission set resolving exactly the given kinds.
     *
     * @param kinds the mention kinds Discord may resolve
     * @return a new permission set
     * @throws NullPointerException if {@code kinds} or any element is
     *                              {@code null}
     */
    public static AllowedMentions of(Kind... kinds) {
        Objects.requireNonNull(kinds, "kinds");
        Set<Kind> set = EnumSet.noneOf(Kind.class);
        for (Kind kind : kinds) {
            set.add(Objects.requireNonNull(kind, "kind"));
        }
        return set.isEmpty() ? none() : new AllowedMentions(set);
    }
}
