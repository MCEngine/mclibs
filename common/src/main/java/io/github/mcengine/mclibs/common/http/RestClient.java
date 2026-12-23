package io.github.mcengine.mclibs.common.http;

import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * Reads from one REST API: the base URL, the request headers, status handling
 * and JSON.
 *
 * <p>The API's own headers, which hold its token, go only to addresses under the
 * base URL. An answer may name an address on any host, such as a download link,
 * and that host must not receive the token.</p>
 *
 * <p>Every future fails with a {@link HttpStatusException} on a non-2xx answer
 * and with an {@link IllegalArgumentException} on unreadable JSON, possibly
 * wrapped in a {@link CompletionException}.</p>
 */
public final class RestClient {

    /**
     * Sends the requests.
     */
    private final HttpTransport transport;

    /**
     * The base URL every path is under, without a trailing slash.
     */
    private final String baseUrl;

    /**
     * The {@code User-Agent} sent with every request.
     */
    private final String userAgent;

    /**
     * Supplies the headers only this API may see, read again for every request.
     */
    private final Supplier<Map<String, String>> apiHeaders;

    /**
     * Builds the client.
     *
     * @param transport  Sends the requests.
     * @param baseUrl    The base URL every path is under.
     * @param userAgent  The {@code User-Agent} sent with every request.
     * @param apiHeaders Supplies the headers only this API may see, such as its token.
     */
    public RestClient(HttpTransport transport, String baseUrl, String userAgent, Supplier<Map<String, String>> apiHeaders) {
        this.transport = transport;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.userAgent = userAgent;
        this.apiHeaders = apiHeaders;
    }

    /**
     * URL-encodes one query value or path segment.
     *
     * @param value The raw value.
     * @return The encoded value, with spaces as {@code %20}.
     */
    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Builds an address under the base URL.
     *
     * @param pathAndQuery The path, starting with {@code /} or {@code ?}, already encoded.
     * @return The address.
     */
    public URI uri(String pathAndQuery) {
        return URI.create(this.baseUrl + pathAndQuery);
    }

    /**
     * Fetches an address, which may be on another host.
     *
     * @param uri    The address.
     * @param accept The {@code Accept} header; null for none.
     * @return A future completing with the 2xx answer.
     */
    public CompletableFuture<HttpResult> get(URI uri, String accept) {
        return send(HttpCall.get(uri, headers(uri, accept)));
    }

    /**
     * Posts an empty body to a path of the API.
     *
     * @param pathAndQuery The path and query.
     * @param accept       The {@code Accept} header; null for none.
     * @return A future completing with the 2xx answer.
     */
    public CompletableFuture<HttpResult> post(String pathAndQuery, String accept) {
        URI uri = uri(pathAndQuery);
        return send(HttpCall.post(uri, headers(uri, accept)));
    }

    /**
     * Fetches and parses a JSON document.
     *
     * @param pathAndQuery The path and query.
     * @return A future completing with the document.
     */
    public CompletableFuture<JsonNode> getJson(String pathAndQuery) {
        return get(uri(pathAndQuery), "application/json").thenApply(result -> Json.parse(result.text()));
    }

    /**
     * Turns a 404 into an empty result and keeps every other failure.
     *
     * @param answer The future to read.
     * @param <T>    The result type.
     * @return A future completing with the result, or empty on a 404.
     */
    public static <T> CompletableFuture<Optional<T>> optional(CompletableFuture<T> answer) {
        return answer.handle((value, failure) -> {
            if (failure == null) {
                return Optional.of(value);
            }
            Throwable cause = (failure instanceof CompletionException && failure.getCause() != null)
                    ? failure.getCause() : failure;
            if (cause instanceof HttpStatusException status && status.result().status() == 404) {
                return Optional.empty();
            }
            throw new CompletionException(cause);
        });
    }

    /**
     * Builds a request's headers.
     *
     * @param uri    The address.
     * @param accept The {@code Accept} header; null for none.
     * @return The headers.
     */
    private Map<String, String> headers(URI uri, String accept) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("User-Agent", this.userAgent);
        if (accept != null) {
            headers.put("Accept", accept);
        }
        if (isApi(uri)) {
            headers.putAll(this.apiHeaders.get());
        }
        return headers;
    }

    /**
     * Reports whether an address is under the base URL.
     *
     * @param uri The address.
     * @return True for the API itself.
     */
    private boolean isApi(URI uri) {
        String address = uri.toString();
        if (!address.startsWith(this.baseUrl)) {
            return false;
        }
        String rest = address.substring(this.baseUrl.length());
        // Without this check "https://api.example.com.evil.test" would pass.
        return rest.isEmpty() || rest.startsWith("/") || rest.startsWith("?");
    }

    /**
     * Sends a request, failing the future on a non-2xx answer.
     *
     * @param call The request.
     * @return A future completing with the 2xx answer.
     */
    private CompletableFuture<HttpResult> send(HttpCall call) {
        return this.transport.send(call).thenApply(result -> {
            if (!result.isSuccess()) {
                throw new HttpStatusException(result);
            }
            return result;
        });
    }
}
