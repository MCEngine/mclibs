package io.github.mcengine.mclibs.common.central;

import com.sun.net.httpserver.HttpServer;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountNameTakenException;
import io.github.mcengine.mclibs.api.account.NamedAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CentralAccountNamesTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Account CLAN = new Account("clan", ID);
    private static final String ROW = "{\"account_type\":\"clan\",\"account_uuid\":\"" + ID + "\",\"name\":\"red-fox\"}";
    private static final String NAME_PATH = "/api/x/accounts/clan/" + ID + "/name";

    /** Method and path with the status and body to answer; anything else is a 404. */
    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private HttpServer server;
    private CentralHttpClient client;
    private CentralAccountNames names;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/", exchange -> {
            String request = exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String answer = this.answers.getOrDefault(request.strip(), "404 {}");
            byte[] body = answer.substring(4).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(Integer.parseInt(answer.substring(0, 3)), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        this.server.start();
        this.client = new CentralHttpClient("http://127.0.0.1:" + this.server.getAddress().getPort(), "secret", Duration.ofSeconds(5));
        this.names = new CentralAccountNames(this.client, "/api/x");
    }

    @AfterEach
    void stop() {
        this.client.close();
        this.server.stop(0);
    }

    @Test
    void findsAndSearchesByTheStoredForm() {
        this.answers.put("GET /api/x/account-names/clan/red-fox", "200 {\"account\":" + ROW + "}");
        this.answers.put("GET /api/x/account-names?account_type=clan&name=red-&limit=100", "200 {\"accounts\":[" + ROW + "]}");
        assertEquals(Optional.of(CLAN), this.names.find("clan", "Red Fox").join());
        assertEquals(Optional.empty(), this.names.find("clan", "blue").join());
        assertEquals(List.of(new NamedAccount(CLAN, "red-fox")), this.names.search("clan", "Red-", 500).join());
        assertInstanceOf(IllegalArgumentException.class,
                assertThrows(CompletionException.class, () -> this.names.find("clan", "a_b").join()).getCause());
    }

    @Test
    void readsSetsAndTakesAwayAName() {
        assertEquals(Optional.empty(), this.names.name(CLAN).join());
        this.answers.put("GET " + NAME_PATH, "200 {\"account\":" + ROW + "}");
        this.answers.put("PUT " + NAME_PATH + " {\"name\":\"red-fox\"}", "200 {\"name\":\"red-fox\"}");
        this.answers.put("PUT " + NAME_PATH + " {\"name\":\"taken\"}", "409 {}");
        this.answers.put("DELETE " + NAME_PATH, "200 {\"cleared\":true}");
        assertEquals(Optional.of("red-fox"), this.names.name(CLAN).join());
        assertEquals("red-fox", this.names.set(CLAN, "Red Fox").join());
        assertNull(this.names.set(CLAN, null).join());
        assertInstanceOf(AccountNameTakenException.class,
                assertThrows(CompletionException.class, () -> this.names.set(CLAN, "taken").join()).getCause());
    }
}
