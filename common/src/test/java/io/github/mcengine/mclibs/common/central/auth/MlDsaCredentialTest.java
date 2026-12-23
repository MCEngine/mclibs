package io.github.mcengine.mclibs.common.central.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bouncycastle.crypto.params.MLDSAParameters;
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters;
import org.bouncycastle.crypto.params.MLDSAPublicKeyParameters;
import org.bouncycastle.crypto.signers.MLDSASigner;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the signatures interoperate with the central server, which verifies
 * with @noble/post-quantum.
 */
class MlDsaCredentialTest {

    private static final String VECTOR_MESSAGE = "MCC-MLDSA65-v1\nGET\n/api/mcrealm/worlds\n1767225600000\nAAAAAAAAAAAAAAAAAAAAAA\n"
            + SignedMessageTest.EMPTY_SHA256;

    private static boolean verify(MLDSAPublicKeyParameters publicKey, byte[] message, byte[] signature) {
        MLDSASigner verifier = new MLDSASigner();
        verifier.init(false, publicKey);
        verifier.update(message, 0, message.length);
        return verifier.verifySignature(signature);
    }

    private static JsonObject vector() throws IOException {
        try (InputStream in = MlDsaCredentialTest.class.getClassLoader().getResourceAsStream("central/mldsa65-vector.json")) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void theSeedDerivesTheSamePublicKeyAsTheServer() throws IOException {
        MLDSAPrivateKeyParameters privateKey = new MLDSAPrivateKeyParameters(MLDSAParameters.ml_dsa_65, MlDsaKeyTest.countingSeed());
        String publicKeySha256 = Sha256.hex(privateKey.getPublicKeyParameters().getEncoded());
        assertEquals("d666806e11cee19a7c989f7445f90dd419cf4d2d51db8c0fdb4c0f0a542238c9", publicKeySha256);
        assertEquals(vector().get("public_key_sha256").getAsString(), publicKeySha256);
    }

    @Test
    void aSignatureMadeByTheServerLibraryVerifies() throws IOException {
        JsonObject vector = vector();
        assertTrue(vector.get("verify").getAsBoolean());
        byte[] publicKey = Base64.getDecoder().decode(vector.get("public_key_b64").getAsString());
        byte[] signature = Base64.getDecoder().decode(vector.get("signature_b64").getAsString());
        assertEquals(vector.get("public_key_sha256").getAsString(), Sha256.hex(publicKey));
        MLDSAPublicKeyParameters key = new MLDSAPublicKeyParameters(MLDSAParameters.ml_dsa_65, publicKey);
        assertTrue(verify(key, VECTOR_MESSAGE.getBytes(StandardCharsets.UTF_8), signature));
        assertFalse(verify(key, (VECTOR_MESSAGE + "x").getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void theHeaderCarriesAVerifiableSignature() {
        MlDsaKey key = MlDsaKey.parse(MlDsaKeyTest.KEY).orElseThrow();
        String header = new MlDsaCredential(key, () -> 1767225600000L, new SecureRandom())
                .authorization("post", "/api/mcrealm/worlds?x=1", SignedMessageTest.EMPTY_SHA256);
        assertTrue(header.startsWith("MCC-MLDSA65 "));
        Map<String, String> fields = new HashMap<>();
        for (String part : header.substring("MCC-MLDSA65 ".length()).split(",")) {
            int equals = part.indexOf('=');
            fields.put(part.substring(0, equals), part.substring(equals + 1));
        }
        assertEquals(key.id().toString(), fields.get("key"));
        assertEquals("1767225600000", fields.get("ts"));
        assertEquals(16, Base64.getUrlDecoder().decode(fields.get("nonce")).length);
        assertFalse(fields.get("sig").contains("="));

        byte[] message = SignedMessage.canonical("POST", "/api/mcrealm/worlds?x=1", 1767225600000L,
                fields.get("nonce"), SignedMessageTest.EMPTY_SHA256);
        MLDSAPublicKeyParameters publicKey = new MLDSAPrivateKeyParameters(MLDSAParameters.ml_dsa_65, key.seed()).getPublicKeyParameters();
        assertTrue(verify(publicKey, message, Base64.getUrlDecoder().decode(fields.get("sig"))));
    }

    @Test
    void everyRequestGetsAFreshNonce() {
        MlDsaCredential credential = new MlDsaCredential(MlDsaKey.parse(MlDsaKeyTest.KEY).orElseThrow(), () -> 1L, new SecureRandom());
        assertNotEquals(credential.authorization("GET", "/", SignedMessageTest.EMPTY_SHA256),
                credential.authorization("GET", "/", SignedMessageTest.EMPTY_SHA256));
    }

    @Test
    void theKeyChoosesTheCredential() {
        assertInstanceOf(MlDsaCredential.class, CentralCredentials.from(MlDsaKeyTest.KEY));
        CentralCredential bearer = CentralCredentials.from("master-key");
        assertInstanceOf(BearerCredential.class, bearer);
        assertEquals("Bearer master-key", bearer.authorization("GET", "/", SignedMessageTest.EMPTY_SHA256));
    }
}
