package io.github.mcengine.mclibs.common.http;

/**
 * A server answered with a status that is not 2xx.
 *
 * <p>The message holds the status only, never the URL or the body, so it is
 * safe to log.</p>
 */
public final class HttpStatusException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * The answer.
     */
    private final transient HttpResult result;

    /**
     * Builds the error for an answer.
     *
     * @param result The answer.
     */
    public HttpStatusException(HttpResult result) {
        super("HTTP " + result.status());
        this.result = result;
    }

    /**
     * Gets the answer, for its status, headers and body.
     *
     * @return The answer.
     */
    public HttpResult result() {
        return this.result;
    }
}
