package io.github.mcengine.mclibs.common.central.auth;

/**
 * Produces the {@code Authorization} header of one central request.
 */
public interface CentralCredential {

    /**
     * @param method        the HTTP method, such as {@code GET}
     * @param pathAndQuery  the request path with its query exactly as sent, such as {@code /api/mcrealm/worlds}
     * @param bodySha256Hex the lower-case hex SHA-256 of the exact body bytes sent (of zero bytes when there is no body)
     * @return the {@code Authorization} header value
     */
    String authorization(String method, String pathAndQuery, String bodySha256Hex);
}
