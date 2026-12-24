package io.github.mcengine.mclibs.common.git;

import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitRelease;
import io.github.mcengine.mclibs.api.git.GitTag;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * What the GitHub and GitLab REST APIs have in common. A subclass names the
 * paths and converts the documents.
 */
public abstract class RestGitHost implements GitHost {

    /**
     * The page size, which is the most both hosts accept.
     */
    private static final int PER_PAGE = 100;

    /**
     * Sends the requests, with the host's headers.
     */
    private final RestClient rest;

    /**
     * Builds the host.
     *
     * @param transport Sends the requests.
     * @param baseUrl   The API's base URL.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @param headers   The headers only the host itself may see.
     */
    protected RestGitHost(HttpTransport transport, String baseUrl, String userAgent, Map<String, String> headers) {
        Map<String, String> fixed = Map.copyOf(headers);
        this.rest = new RestClient(transport, baseUrl, userAgent, () -> fixed);
    }

    // --- What a subclass supplies. ---

    /**
     * Names the path of the newest release.
     *
     * @param project The project.
     * @return The path.
     */
    protected abstract String latestReleasePath(String project);

    /**
     * Names the path of one release.
     *
     * @param project The project.
     * @param tag     The tag.
     * @return The path.
     */
    protected abstract String releasePath(String project, String tag);

    /**
     * Names the path of the tag list.
     *
     * @param project The project.
     * @return The path, without a query.
     */
    protected abstract String tagsPath(String project);

    /**
     * Converts a release document.
     *
     * @param project The project.
     * @param json    The document.
     * @return The release.
     */
    protected abstract GitRelease toRelease(String project, JsonNode json);

    /**
     * Converts a tag document.
     *
     * @param json The document.
     * @return The tag.
     */
    protected abstract GitTag toTag(JsonNode json);

    // --- The shared operations. ---

    @Override
    public final CompletableFuture<Optional<GitRelease>> latestRelease(String project) {
        return RestClient.optional(this.rest.getJson(latestReleasePath(project)).thenApply(json -> toRelease(project, json)));
    }

    @Override
    public final CompletableFuture<Optional<GitRelease>> release(String project, String tag) {
        return RestClient.optional(this.rest.getJson(releasePath(project, tag)).thenApply(json -> toRelease(project, json)));
    }

    @Override
    public final CompletableFuture<List<GitTag>> tags(String project) {
        CompletableFuture<List<GitTag>> all =
                tagPages(this.rest.uri(tagsPath(project) + "?per_page=" + PER_PAGE), new ArrayList<>());
        return RestClient.optional(all).thenApply(tags -> tags.orElse(List.of()));
    }

    @Override
    public final CompletableFuture<byte[]> download(String url) {
        URI uri = URI.create(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) && !this.rest.isApi(uri)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("A file is only downloaded over https"));
        }
        return this.rest.get(uri, "application/octet-stream").thenApply(HttpResult::body);
    }

    /**
     * Gets the client, for the operations only one host has.
     *
     * @return The client.
     */
    protected final RestClient rest() {
        return this.rest;
    }

    /**
     * Reads a path as text.
     *
     * @param path   The path and query.
     * @param accept The {@code Accept} header; null for none.
     * @return A future completing with the text, or empty on a 404.
     */
    protected final CompletableFuture<Optional<String>> text(String path, String accept) {
        return RestClient.optional(this.rest.get(this.rest.uri(path), accept).thenApply(HttpResult::text));
    }

    /**
     * Keeps a requested count within what one page holds.
     *
     * @param limit The requested count.
     * @return A count from 1 to the page size.
     */
    protected static int pageSize(int limit) {
        return Math.clamp(limit, 1, PER_PAGE);
    }

    /**
     * Reads one page of tags and the pages after it.
     *
     * @param page  The page's address.
     * @param found The tags found so far.
     * @return A future completing with every tag.
     */
    private CompletableFuture<List<GitTag>> tagPages(URI page, List<GitTag> found) {
        return this.rest.get(page, "application/json").thenCompose(result -> {
            Json.parse(result.text()).elements().forEach(tag -> found.add(toTag(tag)));
            Optional<URI> next = result.header("link").flatMap(LinkHeader::next);
            return next.isPresent()
                    ? tagPages(next.get(), found)
                    : CompletableFuture.completedFuture(List.copyOf(found));
        });
    }
}
