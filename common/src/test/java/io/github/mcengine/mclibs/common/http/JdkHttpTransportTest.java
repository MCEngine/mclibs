package io.github.mcengine.mclibs.common.http;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks requests against a local server, and what a redirect carries along.
 */
class JdkHttpTransportTest {

    private static final Map<String, String> HEADERS = Map.of("PRIVATE-TOKEN", "fake", "Accept", "text/plain");

    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/echo", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().add("X-Method", exchange.getRequestMethod());
            exchange.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        this.server.createContext("/moved", exchange -> {
            exchange.getResponseHeaders().add("Location", "/echo");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        this.server.start();
    }

    @AfterEach
    void stop() {
        this.server.stop(0);
    }

    private URI uri(String path) {
        return URI.create("http://" + this.server.getAddress().getHostString() + ":" + this.server.getAddress().getPort() + path);
    }

    private static Optional<HttpCall> redirect(String from, String to) {
        return JdkHttpTransport.redirect(HttpCall.get(URI.create(from), HEADERS),
                new HttpResult(302, Map.of("location", List.of(to)), null, null));
    }

    @Test
    void sendsTheBodyAndLowercasesHeaderNames() {
        try (JdkHttpTransport transport = new JdkHttpTransport(Duration.ofSeconds(5))) {
            HttpResult result = transport.send(HttpCall.post(uri("/echo"), Map.of(), "héllo")).join();

            assertEquals("héllo", result.text());
            assertEquals(Optional.of("POST"), result.header("X-Method"));
        }
    }

    @Test
    void followsARedirectOnlyWhenAsked() {
        try (JdkHttpTransport follows = new JdkHttpTransport(Duration.ofSeconds(5));
                JdkHttpTransport stays = new JdkHttpTransport(Duration.ofSeconds(5), Duration.ofSeconds(5), false)) {
            assertEquals(uri("/echo"), follows.send(HttpCall.get(uri("/moved"), Map.of())).join().finalUri());
            assertEquals(302, stays.send(HttpCall.get(uri("/moved"), Map.of())).join().status());
            assertEquals(302, follows.send(HttpCall.post(uri("/moved"), Map.of())).join().status());
        }
    }

    @Test
    void aRedirectToAnotherHostLeavesTheTokenBehind() {
        assertEquals(HEADERS, redirect("https://git.test/a", "/b").orElseThrow().headers());
        assertEquals(Map.of("Accept", "text/plain"), redirect("https://git.test/a", "https://files.test/b").orElseThrow().headers());
        assertFalse(redirect("https://git.test/a", "http://git.test/b").isPresent());
    }
}
