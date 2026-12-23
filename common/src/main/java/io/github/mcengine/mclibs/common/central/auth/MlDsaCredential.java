package io.github.mcengine.mclibs.common.central.auth;

import org.bouncycastle.crypto.CryptoException;
import org.bouncycastle.crypto.params.MLDSAParameters;
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters;
import org.bouncycastle.crypto.signers.MLDSASigner;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.function.LongSupplier;

/**
 * Signs each request with an issued key, using ML-DSA-65 (FIPS 204, pure
 * mode, empty context):
 * {@code Authorization: MCC-MLDSA65 key=<uuid>,ts=<ms>,nonce=<nonce>,sig=<signature>}.
 * The server accepts a signature for 60 seconds and each nonce once, so a
 * captured request cannot be replayed and the key itself never travels.
 */
public final class MlDsaCredential implements CentralCredential {

    private static final int NONCE_BYTES = 16;
    private static final Base64.Encoder BASE64URL = Base64.getUrlEncoder().withoutPadding();

    private final String keyId;
    private final MLDSAPrivateKeyParameters privateKey;
    private final LongSupplier clock;
    private final SecureRandom random;

    /**
     * @param key    the issued key
     * @param clock  the current time in Unix milliseconds, such as {@code System::currentTimeMillis}
     * @param random the source of nonces
     */
    public MlDsaCredential(MlDsaKey key, LongSupplier clock, SecureRandom random) {
        this.keyId = key.id().toString();
        this.privateKey = new MLDSAPrivateKeyParameters(MLDSAParameters.ml_dsa_65, key.seed());
        this.clock = clock;
        this.random = random;
    }

    @Override
    public String authorization(String method, String pathAndQuery, String bodySha256Hex) {
        long timestamp = clock.getAsLong();
        String nonce = nonce();
        byte[] message = SignedMessage.canonical(method, pathAndQuery, timestamp, nonce, bodySha256Hex);
        return "MCC-MLDSA65 key=" + keyId + ",ts=" + timestamp + ",nonce=" + nonce + ",sig=" + BASE64URL.encodeToString(sign(message));
    }

    private String nonce() {
        byte[] bytes = new byte[NONCE_BYTES];
        random.nextBytes(bytes);
        return BASE64URL.encodeToString(bytes);
    }

    private byte[] sign(byte[] message) {
        MLDSASigner signer = new MLDSASigner();
        signer.init(true, privateKey);
        signer.update(message, 0, message.length);
        try {
            return signer.generateSignature();
        } catch (CryptoException e) {
            throw new IllegalStateException("Could not sign a central request", e);
        }
    }
}
