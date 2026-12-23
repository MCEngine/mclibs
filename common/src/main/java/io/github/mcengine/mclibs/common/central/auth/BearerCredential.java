package io.github.mcengine.mclibs.common.central.auth;

/**
 * Sends the master key as {@code Authorization: Bearer <key>}.
 */
public final class BearerCredential implements CentralCredential {

    private final String key;

    /**
     * @param key the central server's master key
     */
    public BearerCredential(String key) {
        this.key = key == null ? "" : key;
    }

    @Override
    public String authorization(String method, String pathAndQuery, String bodySha256Hex) {
        return "Bearer " + key;
    }
}
