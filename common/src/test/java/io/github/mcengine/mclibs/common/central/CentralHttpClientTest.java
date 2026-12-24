package io.github.mcengine.mclibs.common.central;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import io.github.mcengine.mclibs.common.central.auth.MlDsaKey;
import io.github.mcengine.mclibs.common.central.auth.Sha256;
import io.github.mcengine.mclibs.common.central.auth.SignedMessage;
import org.bouncycastle.crypto.params.MLDSAParameters;
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters;
import org.bouncycastle.crypto.signers.MLDSASigner;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CentralHttpClientTest {

    private final AtomicReference<String> seen = new AtomicReference<>();
    private HttpServer server;
    private CentralHttpClient client;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        answer("/base/items", 200, "{\"name\":\"sword\"}");
        answer("/base/broken", 500, "{}");
        answer("/base/health", 200, "ok");
        this.server.start();
        this.client = new CentralHttpClient(url(), "secret", Duration.ofSeconds(5));
    }

    private String url() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort() + "/base//";
    }

    @AfterEach
    void stop() {
        this.client.close();
        this.server.stop(0);
    }

    @Test
    void readsJsonWithTheToken() {
        assertEquals("sword", this.client.read("/items", "none",
                json -> json.getAsJsonObject().get("name").getAsString()).join());
        assertEquals("GET Bearer secret ", this.seen.get());
    }

    @Test
    void sendsNullsInTheBody() {
        JsonObject body = new JsonObject();
        body.add("name", null);
        this.client.write("PUT", "/items", body).join();
        assertEquals("PUT Bearer secret {\"name\":null}", this.seen.get());
    }

    @Test
    void aMissingResourceIsNotAnError() {
        assertEquals("none", this.client.read("/unknown", "none", json -> "found").join());
    }

    @Test
    void anErrorStatusFailsTheCall() {
        CompletionException failure = assertThrows(CompletionException.class,
                () -> this.client.write("POST", "/broken", null).join());
        assertEquals(500, assertInstanceOf(CentralServerException.class, failure.getCause()).status());
        assertThrows(CompletionException.class, () -> this.client.read("/broken", "none", json -> "x").join());
    }

    @Test
    void checksHealth() {
        this.client.checkHealth().join();
    }

    @Test
    void anIssuedKeySignsTheRequestAndNeverTravels() {
        byte[] seed = new byte[MlDsaKey.SEED_BYTES];
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(seed);
        UUID id = UUID.randomUUID();
        JsonObject body = new JsonObject();
        body.addProperty("name", "\u0e14\u0e32\u0e1a");
        try (CentralHttpClient signing = new CentralHttpClient(url(), "mcc_" + id + "." + secret, Duration.ofSeconds(5))) {
            signing.write("PUT", "/items?page=1", body).join();
        }
        Matcher header = Pattern.compile("PUT MCC-MLDSA65 key=" + id + ",ts=(\\d+),nonce=([^,]+),sig=(\\S+) (.*)")
                .matcher(this.seen.get());
        assertTrue(header.matches(), this.seen.get());
        MLDSASigner verifier = new MLDSASigner();
        verifier.init(false, new MLDSAPrivateKeyParameters(MLDSAParameters.ml_dsa_65, seed).getPublicKeyParameters());
        byte[] message = SignedMessage.canonical("PUT", "/base/items?page=1", Long.parseLong(header.group(1)),
                header.group(2), Sha256.hex(header.group(4).getBytes(StandardCharsets.UTF_8)));
        verifier.update(message, 0, message.length);
        assertTrue(verifier.verifySignature(Base64.getUrlDecoder().decode(header.group(3))));
    }

    @Test
    void anAnswerThatStallsInItsBodyFailsTheCall() {
        this.server.createContext("/base/stalled", exchange -> {
            exchange.sendResponseHeaders(200, 100);
            exchange.getResponseBody().write('{');
            exchange.getResponseBody().flush();
        });
        try (CentralHttpClient impatient = new CentralHttpClient(url(), "secret", Duration.ofMillis(300))) {
            CompletionException failure = assertThrows(CompletionException.class,
                    () -> impatient.write("GET", "/stalled", null).orTimeout(5, TimeUnit.SECONDS).join());
            assertInstanceOf(TimeoutException.class, failure.getCause());
        }
    }

    @Test
    void asksAgainWhenTheServerIsBusy() {
        AtomicInteger calls = new AtomicInteger();
        this.server.createContext("/base/busy", exchange -> {
            boolean busy = calls.incrementAndGet() == 1;
            exchange.getResponseHeaders().add("Retry-After", "1");
            exchange.sendResponseHeaders(busy ? 429 : 204, -1);
            exchange.close();
        });
        this.client.write("PUT", "/busy", new JsonObject()).join();
        assertEquals(2, calls.get());
    }

    @Test
    void refusesAUrlThatIsNotHttps() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralHttpClient("http://central.example.com", "secret", Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new CentralHttpClient("localhost:3000", "secret", Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new CentralHttpClient("", "secret", Duration.ofSeconds(1)));
    }

    private void answer(String path, int status, String reply) {
        this.server.createContext(path, exchange -> {
            this.seen.set(exchange.getRequestMethod() + " " + exchange.getRequestHeaders().getFirst("Authorization")
                    + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
