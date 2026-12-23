package io.github.mcengine.mclibs.common.http;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks headers, status handling and where the token goes.
 */
class RestClientTest {

    private HttpCall last;

    private RestClient client(int status, String body) {
        return new RestClient(call -> {
            this.last = call;
            return CompletableFuture.completedFuture(
                    new HttpResult(status, Map.of(), body.getBytes(StandardCharsets.UTF_8), call.uri()));
        }, "https://api.test/v1/", "tests", () -> Map.of("Authorization", "fake"));
    }

    @Test
    void readsJsonUnderTheBaseUrl() {
        assertEquals("1", client(200, "{\"a\":1}").getJson("/x?q=" + RestClient.encode("a b/c")).join().get("a").text());
        assertEquals("https://api.test/v1/x?q=a%20b%2Fc", this.last.uri().toString());
        assertEquals(Map.of("User-Agent", "tests", "Accept", "application/json", "Authorization", "fake"), this.last.headers());
    }

    @Test
    void givesTheTokenToTheApiOnly() {
        RestClient client = client(200, "");
        for (String other : new String[] {"https://files.test/v1/x", "https://api.test/v10/x", "https://api.test/v1.evil.test/x"}) {
            client.get(URI.create(other), null).join();
            assertEquals(Map.of("User-Agent", "tests"), this.last.headers(), other);
        }
        client.get(URI.create("https://api.test/v1?x=1"), null).join();
        assertTrue(this.last.headers().containsKey("Authorization"));
    }

    @Test
    void failsOnARefusalWithItsAnswer() {
        CompletionException failure = assertThrows(CompletionException.class, () -> client(403, "secret").getJson("/x").join());

        HttpStatusException status = assertInstanceOf(HttpStatusException.class, failure.getCause());
        assertEquals(403, status.result().status());
        assertFalse(status.getMessage().contains("secret"));
    }

    @Test
    void onlyA404IsEmpty() {
        assertEquals(Optional.empty(), RestClient.optional(client(404, "").getJson("/x")).join());
        assertThrows(CompletionException.class, () -> RestClient.optional(client(500, "").getJson("/x")).join());
        assertThrows(CompletionException.class, () -> RestClient.optional(client(200, "{").getJson("/x")).join());
    }
}
