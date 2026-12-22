package io.github.mcengine.mclibs.common.central;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        this.client = new CentralHttpClient("http://127.0.0.1:" + this.server.getAddress().getPort() + "/base//",
                "secret", Duration.ofSeconds(5));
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
    void refusesAUrlThatIsNotHttp() {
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
