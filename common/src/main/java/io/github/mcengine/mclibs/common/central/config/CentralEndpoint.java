package io.github.mcengine.mclibs.common.central.config;

/**
 * Where the central server is and how to reach it.
 *
 * @param url            the base URL, such as {@code https://central.example.com}; blank when unset
 * @param apiKey         the API key: an issued {@code mcc_} key or the master key; blank when unset
 * @param timeoutSeconds the per-request timeout, at least 1
 */
public record CentralEndpoint(String url, String apiKey, int timeoutSeconds) {

    /** The config key and environment variable of the base URL. */
    public static final String URL_NAME = "MCCENTRAL_SERVER_URL";

    /** The config key and environment variable of the API key. */
    public static final String API_KEY_NAME = "MCCENTRAL_SERVER_API_KEY";

    /** The timeout used when none is configured. */
    public static final int DEFAULT_TIMEOUT_SECONDS = 10;

    /**
     * Normalizes the values: {@code null} becomes blank, trailing slashes are
     * dropped from the URL and the timeout is at least 1 second.
     */
    public CentralEndpoint {
        url = withoutTrailingSlash(url == null ? "" : url.trim());
        apiKey = apiKey == null ? "" : apiKey.trim();
        timeoutSeconds = Math.max(1, timeoutSeconds);
    }

    private static String withoutTrailingSlash(String url) {
        String result = url;
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    /** @return the key is hidden so the endpoint can be logged */
    @Override
    public String toString() {
        return "CentralEndpoint[url=" + url + ", apiKey=" + (apiKey.isEmpty() ? "unset" : "set")
                + ", timeoutSeconds=" + timeoutSeconds + "]";
    }
}
