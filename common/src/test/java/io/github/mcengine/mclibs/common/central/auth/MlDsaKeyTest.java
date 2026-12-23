package io.github.mcengine.mclibs.common.central.auth;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MlDsaKeyTest {

    static final String KEY = "mcc_6f1c2b9e-3d4a-4c5b-8e7f-0a1b2c3d4e5f.AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8";

    static byte[] countingSeed() {
        byte[] seed = new byte[32];
        for (int i = 0; i < seed.length; i++) {
            seed[i] = (byte) i;
        }
        return seed;
    }

    @Test
    void anIssuedKeyIsParsed() {
        MlDsaKey key = MlDsaKey.parse(KEY).orElseThrow();
        assertEquals(UUID.fromString("6f1c2b9e-3d4a-4c5b-8e7f-0a1b2c3d4e5f"), key.id());
        assertArrayEquals(countingSeed(), key.seed());
    }

    @Test
    void otherTextIsNotAnIssuedKey() {
        assertTrue(MlDsaKey.parse(null).isEmpty());
        assertTrue(MlDsaKey.parse("a-master-key").isEmpty());
        assertTrue(MlDsaKey.parse("mcc_not-a-uuid.AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8").isEmpty());
        assertTrue(MlDsaKey.parse(KEY + "x").isEmpty());
        assertTrue(MlDsaKey.parse(KEY.replace('.', '_')).isEmpty());
    }

    @Test
    void theSeedIsCopied() {
        MlDsaKey key = MlDsaKey.parse(KEY).orElseThrow();
        key.seed()[0] = 9;
        assertEquals(0, key.seed()[0]);
        assertTrue(!key.toString().contains("AAEC"));
    }
}
