package io.github.mcengine.mclibs.common.central;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A JSON client for the MCEngine central server. Every call is asynchronous,
 * and a call that did not succeed fails its future.
 */
public final class CentralHttpClient implements AutoCloseable {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private static final int NOT_FOUND = 404;

    private final HttpClient client;
    private final String baseUrl;
    private final String token;
    private final Duration timeout;

    /**
     * Creates a client.
     *
     * @param baseUrl The server URL, with or without a trailing slash.
     * @param token   The bearer token.
     * @param timeout How long to wait for a connection and for a reply.
     * @throws IllegalArgumentException When the URL is not an HTTP URL.
     */
    public CentralHttpClient(String baseUrl, String token, Duration timeout) {
        this.baseUrl = baseUrl.strip().replaceAll("/+$", "");
        String scheme = URI.create(this.baseUrl).getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("The central server URL must start with http:// or https://");
        }
        this.token = token;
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
        HttpRequest request;
        try {
            request = request(path)
                    .header("Authorization", "Bearer " + this.token)
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                    .build();
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        return this.client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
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
        return this.client.sendAsync(request("/health").GET().build(), HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> requireSuccess("GET", "/health", response));
    }

    /** Stops the client without waiting for requests still running. */
    @Override
    public void close() {
        this.client.shutdownNow();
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
