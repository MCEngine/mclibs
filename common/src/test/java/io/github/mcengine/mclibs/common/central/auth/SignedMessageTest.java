package io.github.mcengine.mclibs.common.central.auth;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SignedMessageTest {

    static final String EMPTY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @Test
    void theSixLinesAreJoinedByNewlines() {
        byte[] message = SignedMessage.canonical("get", "/api/mcrealm/worlds", 1767225600000L, "AAAAAAAAAAAAAAAAAAAAAA", EMPTY_SHA256);
        assertEquals("MCC-MLDSA65-v1\nGET\n/api/mcrealm/worlds\n1767225600000\nAAAAAAAAAAAAAAAAAAAAAA\n" + EMPTY_SHA256,
                new String(message, StandardCharsets.UTF_8));
    }

    @Test
    void theHashOfNoBodyIsTheEmptyDigest() {
        assertEquals(EMPTY_SHA256, Sha256.hex(new byte[0]));
    }
}
