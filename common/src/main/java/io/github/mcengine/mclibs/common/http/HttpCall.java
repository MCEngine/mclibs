package io.github.mcengine.mclibs.common.http;

import java.net.URI;
import java.util.Map;

/**
 * One HTTP request.
 *
 * @param method  The HTTP method; {@code GET} when blank.
 * @param uri     The full request URI.
 * @param headers The request headers.
 * @param body    The request body; empty for none.
 */
public record HttpCall(String method, URI uri, Map<String, String> headers, String body) {

    /**
     * Normalizes the fields and copies the headers.
     */
    public HttpCall {
        method = (method == null || method.isBlank()) ? "GET" : method;
        headers = (headers == null) ? Map.of() : Map.copyOf(headers);
        body = (body == null) ? "" : body;
    }

    /**
     * Builds a {@code GET} request.
     *
     * @param uri     The URI.
     * @param headers The headers.
     * @return The request.
     */
    public static HttpCall get(URI uri, Map<String, String> headers) {
        return new HttpCall("GET", uri, headers, "");
    }

    /**
     * Builds a {@code POST} request with an empty body.
     *
     * @param uri     The URI.
     * @param headers The headers.
     * @return The request.
     */
    public static HttpCall post(URI uri, Map<String, String> headers) {
        return post(uri, headers, "");
    }

    /**
     * Builds a {@code POST} request.
     *
     * @param uri     The URI.
     * @param headers The headers.
     * @param body    The body, sent as UTF-8.
     * @return The request.
     */
    public static HttpCall post(URI uri, Map<String, String> headers, String body) {
        return new HttpCall("POST", uri, headers, body);
    }

    /**
     * Describes the request without its headers, body, path or query, any of
     * which can hold a token.
     *
     * @return The method and host.
     */
    @Override
    public String toString() {
        return "HttpCall[" + this.method + ' ' + (this.uri == null ? "" : this.uri.getHost()) + ']';
    }
}
