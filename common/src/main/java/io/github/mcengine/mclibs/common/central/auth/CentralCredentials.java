package io.github.mcengine.mclibs.common.central.auth;

import java.security.SecureRandom;

/**
 * Chooses how to authenticate from the configured key.
 */
public final class CentralCredentials {

    private CentralCredentials() {
    }

    /**
     * @param apiKey the configured API key
     * @return an ML-DSA-65 signer for an issued {@code mcc_} key, otherwise the key as a bearer token
     */
    public static CentralCredential from(String apiKey) {
        return MlDsaKey.parse(apiKey)
                .<CentralCredential>map(key -> new MlDsaCredential(key, System::currentTimeMillis, new SecureRandom()))
                .orElseGet(() -> new BearerCredential(apiKey));
    }
}
