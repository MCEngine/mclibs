package io.github.mcengine.mclibs.common.central.config;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Refuses a central URL that would send the API key in the clear: only
 * {@code https} is allowed, except plain {@code http} to this machine.
 */
public final class CentralUrlPolicy {

    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "::1", "[::1]");

    private CentralUrlPolicy() {
    }

    /**
     * @param url the configured base URL
     * @return why the URL is refused, or empty when it may be used
     */
    public static Optional<String> problem(String url) {
        if (url == null || url.isBlank()) {
            return Optional.of(CentralEndpoint.URL_NAME + " is not set in the settings or the environment.");
        }
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            return Optional.of(CentralEndpoint.URL_NAME + " is not a URL.");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (host.isEmpty()) {
            return Optional.of(CentralEndpoint.URL_NAME + " has no host.");
        }
        if (scheme.equals("https") || (scheme.equals("http") && LOOPBACK.contains(host))) {
            return Optional.empty();
        }
        return Optional.of(CentralEndpoint.URL_NAME + " must use https; plain http is allowed only for localhost.");
    }
}
