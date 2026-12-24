package io.github.mcengine.mclibs.common.central;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.common.central.auth.CentralCredential;
import io.github.mcengine.mclibs.common.central.auth.CentralCredentials;
import io.github.mcengine.mclibs.common.central.auth.Sha256;
import io.github.mcengine.mclibs.common.central.config.CentralUrlPolicy;
import io.github.mcengine.mclibs.common.http.HttpDeadline;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * A JSON client for the MCEngine central server. Every call is asynchronous,
 * and a call that did not succeed fails its future.
 *
 * <p>An issued key ({@code mcc_<id>.<seed>}) signs each request with ML-DSA-65
 * and never travels. Any other key is sent as a bearer token.</p>
 */
public final class CentralHttpClient implements AutoCloseable {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private static final int NOT_FOUND = 404;
    private static final int TOO_MANY_REQUESTS = 429;
    /** How often a request is sent again when the server is too busy. */
    private static final int BUSY_RETRIES = 2;
    private static final long MAX_WAIT_SECONDS = 10;
    /** The largest answer read into memory. */
    private static final long MAX_ANSWER_BYTES = 64L * 1024 * 1024;

    private final HttpClient client;
    private final String baseUrl;
    private final CentralCredential credential;
    private final Duration timeout;

    /**
     * Creates a client.
     *
     * @param baseUrl The server URL, with or without a trailing slash.
     * @param token   The API key.
     * @param timeout How long to wait for a connection, and for the whole reply.
     * @throws IllegalArgumentException When the URL is not https, except http to this machine.
     */
    public CentralHttpClient(String baseUrl, String token, Duration timeout) {
        this.baseUrl = baseUrl.strip().replaceAll("/+$", "");
        CentralUrlPolicy.problem(this.baseUrl).ifPresent(problem -> {
            throw new IllegalArgumentException(problem);
        });
        this.credential = CentralCredentials.from(token);
        this.timeout = timeout;
        // Redirects are never followed, so the token only ever reaches the configured host.
        this.client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /**
     * Sends a request and returns whatever the server answers.
     *
     * @param method The HTTP method.
     * @param path   The path after the server URL, starting with a slash.
     * @param body   The JSON body, or null for none.
     * @return A future holding the response, whatever its status.
     */
    public CompletableFuture<HttpResponse<String>> send(String method, String path, JsonObject body) {
        return send(method, path, body, BUSY_RETRIES);
    }

    /** The server did not act on a request it answers with 429, so sending it again is safe for every method. */
    private CompletableFuture<HttpResponse<String>> send(String method, String path, JsonObject body, int retries) {
        HttpRequest request;
        try {
            byte[] content = body == null ? new byte[0] : GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
            HttpRequest.Builder builder = request(path);
            URI uri = builder.build().uri();
            request = builder
                    .header("Authorization", this.credential.authorization(method, signedPath(uri), Sha256.hex(content)))
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofByteArray(content))
                    .build();
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        return exchange(request).thenCompose(response -> {
            if (response.statusCode() != TOO_MANY_REQUESTS || retries == 0) {
                return CompletableFuture.completedFuture(response);
            }
            return CompletableFuture.supplyAsync(() -> send(method, path, body, retries - 1),
                    CompletableFuture.delayedExecutor(waitSeconds(response), TimeUnit.SECONDS)).thenCompose(Function.identity());
        });
    }

    /**
     * Sends a change.
     *
     * @param method The HTTP method.
     * @param path   The path after the server URL.
     * @param body   The JSON body, or null for none.
     * @return A future that completes once the server accepted the change.
     */
    public CompletableFuture<Void> write(String method, String path, JsonObject body) {
        return send(method, path, body).thenAccept(response -> requireSuccess(method, path, response));
    }

    /**
     * Reads a resource.
     *
     * @param path    The path after the server URL.
     * @param missing The value of a resource the server does not have (404).
     * @param parser  Turns the reply into the value.
     * @param <T>     The value type.
     * @return A future holding the value.
     */
    public <T> CompletableFuture<T> read(String path, T missing, Function<JsonElement, T> parser) {
        return send("GET", path, null).thenApply(response -> {
            if (response.statusCode() == NOT_FOUND) {
                return missing;
            }
            requireSuccess("GET", path, response);
            return parser.apply(JsonParser.parseString(response.body()));
        });
    }

    /** {@return a future that completes when the server's {@code /health} answers, and fails otherwise} */
    public CompletableFuture<Void> checkHealth() {
        return exchange(request("/health").GET().build())
                .thenAccept(response -> requireSuccess("GET", "/health", response));
    }

    /** Stops the client without waiting for requests still running. */
    @Override
    public void close() {
        this.client.shutdownNow();
    }

    private CompletableFuture<HttpResponse<String>> exchange(HttpRequest request) {
        return HttpDeadline.within(this.client.sendAsync(request,
                HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofString(), MAX_ANSWER_BYTES)), this.timeout);
    }

    private static long waitSeconds(HttpResponse<String> response) {
        long asked = response.headers().firstValue("Retry-After").filter(value -> value.matches("\\d{1,4}"))
                .map(Long::parseLong).orElse(1L);
        return Math.clamp(asked, 1, MAX_WAIT_SECONDS);
    }

    /** The path and query exactly as the client sends them, which is what the server verifies. */
    private static String signedPath(URI uri) {
        String path = uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        return uri.getRawQuery() == null ? path : path + '?' + uri.getRawQuery();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(this.baseUrl + path)).timeout(this.timeout);
    }

    private static void requireSuccess(String method, String path, HttpResponse<String> response) {
        if (response.statusCode() / 100 != 2) {
            throw new CentralServerException(method, path, response.statusCode());
        }
    }
}
