package io.github.mcengine.mclibs.common.git;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the {@code Link} header that points to the next page of a list.
 */
final class LinkHeader {

    /**
     * One address followed by {@code rel="next"}.
     */
    private static final Pattern NEXT = Pattern.compile("<([^>]+)>[^,<]*;\\s*rel=\"next\"");

    private LinkHeader() {
    }

    /**
     * Finds the address of the next page.
     *
     * @param header The header's value.
     * @return The address, or empty on the last page.
     */
    static Optional<URI> next(String header) {
        Matcher matcher = NEXT.matcher(header);
        return matcher.find() ? Optional.of(URI.create(matcher.group(1))) : Optional.empty();
    }
}
