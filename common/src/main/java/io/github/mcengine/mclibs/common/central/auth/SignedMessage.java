package io.github.mcengine.mclibs.common.central.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The exact bytes an issued key signs for one request. The central server
 * rebuilds the same text and verifies the signature over it.
 */
public final class SignedMessage {

    /** The first line of every signed message: the scheme and its version. */
    public static final String VERSION = "MCC-MLDSA65-v1";

    private SignedMessage() {
    }

    /**
     * @param method        the HTTP method; upper-cased
     * @param pathAndQuery  the request path with its query exactly as sent
     * @param timestampMs   the signing time, in Unix milliseconds
     * @param nonce         the single-use nonce, Base64url without padding
     * @param bodySha256Hex the lower-case hex SHA-256 of the body bytes
     * @return the UTF-8 bytes of the six lines, joined by {@code \n}
     */
    public static byte[] canonical(String method, String pathAndQuery, long timestampMs, String nonce, String bodySha256Hex) {
        String text = VERSION + "\n"
                + method.toUpperCase(Locale.ROOT) + "\n"
                + pathAndQuery + "\n"
                + timestampMs + "\n"
                + nonce + "\n"
                + bodySha256Hex;
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
