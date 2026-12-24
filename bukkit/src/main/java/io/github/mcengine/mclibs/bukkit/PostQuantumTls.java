package io.github.mcengine.mclibs.bukkit;

import javax.net.ssl.SSLContext;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * Tells whether HTTPS connections of this Java use a post-quantum key exchange.
 */
final class PostQuantumTls {

    /** ML-KEM-768 with X25519, the group browsers and servers use. */
    private static final String HYBRID_GROUP = "X25519MLKEM768";

    private PostQuantumTls() {
    }

    /** {@return whether Java offers the hybrid group by default; it does from 25.0.5 on} */
    static boolean available() {
        try {
            String[] groups = SSLContext.getDefault().getDefaultSSLParameters().getNamedGroups();
            return groups != null && Arrays.asList(groups).contains(HYBRID_GROUP);
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }
}
