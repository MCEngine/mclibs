package io.github.mcengine.mclibs.common.http;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The {@link HttpTransport} backed by the JDK's own HTTP client.
 *
 * <p>Requests run on the client's own executor, never on the caller's thread.
 * Redirects are followed for {@code GET} only, never from HTTPS to HTTP, and a
 * redirect to another host carries no header that could hold a token. An
 * answer has a size limit and a time limit.</p>
 */
public final class JdkHttpTransport implements HttpTransport, AutoCloseable {

    /**
     * How many redirects one request may take.
     */
    private static final int MAX_REDIRECTS = 5;

    /**
     * The largest answer read into memory. No plugin jar comes near it.
     */
    private static final long MAX_ANSWER_BYTES = 256L * 1024 * 1024;

    /**
     * How long the body of an answer may take after the request timeout, enough for a large file.
     */
    private static final Duration BODY_TIME = Duration.ofMinutes(5);

    /**
     * The statuses that point a {@code GET} somewhere else.
     */
    private static final Set<Integer> REDIRECTS = Set.of(301, 302, 303, 307, 308);

    /**
     * The headers, in lowercase, that may follow a redirect to another host.
     */
    private static final Set<String> SAFE_HEADERS = Set.of("accept", "user-agent");

    /**
     * The shared client. It never redirects by itself, because the JDK would
     * hand custom headers such as {@code PRIVATE-TOKEN} to the next host.
     */
    private final HttpClient client;

    /**
     * The timeout every request carries.
     */
    private final Duration requestTimeout;

    /**
     * How many redirects to follow.
     */
    private final int maxRedirects;

    /**
     * Builds a transport that follows redirects.
     *
     * @param timeout How long connecting, and each request, may take.
     */
    public JdkHttpTransport(Duration timeout) {
        this(timeout, timeout, true);
    }

    /**
     * Builds a transport.
     *
     * @param connectTimeout  How long connecting may take.
     * @param requestTimeout  How long one request may take, connection included.
     * @param followRedirects Whether a redirected {@code GET} is followed.
     */
    public JdkHttpTransport(Duration connectTimeout, Duration requestTimeout, boolean followRedirects) {
        this.requestTimeout = requestTimeout;
        this.maxRedirects = followRedirects ? MAX_REDIRECTS : 0;
        this.client = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public CompletableFuture<HttpResult> send(HttpCall call) {
        return send(call, this.maxRedirects);
    }

    /**
     * Cancels the running requests and releases the client's threads.
     */
    @Override
    public void close() {
        this.client.shutdownNow();
    }

    /**
     * Sends a request and follows its redirects.
     *
     * @param call          The request.
     * @param redirectsLeft How many redirects may still be followed.
     * @return A future completing with the last response.
     */
    private CompletableFuture<HttpResult> send(HttpCall call, int redirectsLeft) {
        HttpRequest request;
        try {
            request = toRequest(call);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        CompletableFuture<HttpResponse<byte[]>> sent = this.client.sendAsync(request,
                HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(), MAX_ANSWER_BYTES));
        return HttpDeadline.within(sent, this.requestTimeout.plus(BODY_TIME))
                .thenApply(JdkHttpTransport::toResult)
                .thenCompose(result -> {
                    Optional<HttpCall> next = (redirectsLeft > 0) ? redirect(call, result) : Optional.empty();
                    return next.isPresent()
                            ? send(next.get(), redirectsLeft - 1)
                            : CompletableFuture.completedFuture(result);
                });
    }

    /**
     * Converts a request for the JDK client.
     *
     * @param call The request.
     * @return The JDK request.
     */
    private HttpRequest toRequest(HttpCall call) {
        HttpRequest.Builder request = HttpRequest.newBuilder(call.uri()).timeout(this.requestTimeout);
        call.headers().forEach(request::header);
        HttpRequest.BodyPublisher body = call.body().isEmpty()
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(call.body(), StandardCharsets.UTF_8);
        return request.method(call.method().toUpperCase(Locale.ROOT), body).build();
    }

    /**
     * Builds the request a redirect asks for.
     *
     * @param call   The request that was answered.
     * @param result The answer.
     * @return The next request, or empty when the answer is not a redirect to follow.
     */
    static Optional<HttpCall> redirect(HttpCall call, HttpResult result) {
        Optional<String> location = result.header("location");
        if (location.isEmpty() || !REDIRECTS.contains(result.status()) || !"GET".equalsIgnoreCase(call.method())) {
            return Optional.empty();
        }
        URI from = call.uri();
        URI to = from.resolve(location.get());
        if ("https".equalsIgnoreCase(from.getScheme()) && !"https".equalsIgnoreCase(to.getScheme())) {
            return Optional.empty();
        }
        boolean sameOrigin = from.getScheme().equalsIgnoreCase(to.getScheme())
                && from.getAuthority().equalsIgnoreCase(to.getAuthority());
        Map<String, String> headers = new LinkedHashMap<>(call.headers());
        if (!sameOrigin) {
            headers.keySet().removeIf(name -> !SAFE_HEADERS.contains(name.toLowerCase(Locale.ROOT)));
        }
        return Optional.of(HttpCall.get(to, headers));
    }

    /**
     * Converts a JDK response, lowercasing the header names.
     *
     * @param response The response.
     * @return The result.
     */
    private static HttpResult toResult(HttpResponse<byte[]> response) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        response.headers().map().forEach((name, values) -> headers.put(name.toLowerCase(Locale.ROOT), values));
        return new HttpResult(response.statusCode(), headers, response.body(), response.uri());
    }
}
