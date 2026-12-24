package io.github.mcengine.mclibs.common.git.github;

import io.github.mcengine.mclibs.api.git.GitAsset;
import io.github.mcengine.mclibs.api.git.GitRateLimit;
import io.github.mcengine.mclibs.api.git.GitRelease;
import io.github.mcengine.mclibs.api.git.GitRepository;
import io.github.mcengine.mclibs.api.git.GitTag;
import io.github.mcengine.mclibs.common.git.RestGitHost;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.json.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static io.github.mcengine.mclibs.common.http.RestClient.encode;

/**
 * GitHub, over its REST API.
 */
public final class GitHubHost extends RestGitHost {

    /**
     * The API of github.com.
     */
    public static final String DEFAULT_BASE_URL = "https://api.github.com";

    /**
     * The media type that answers with a file's own text.
     */
    private static final String RAW = "application/vnd.github.raw";

    /**
     * Builds the host.
     *
     * @param transport Sends the requests.
     * @param baseUrl   The API's base URL, such as {@link #DEFAULT_BASE_URL}.
     * @param token     The access token; null or blank to read anonymously.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public GitHubHost(HttpTransport transport, String baseUrl, String token, String userAgent) {
        super(transport, baseUrl, userAgent, headers(token));
    }

    /**
     * Builds the headers only GitHub may see.
     *
     * @param token The access token; null or blank for none.
     * @return The headers.
     */
    private static Map<String, String> headers(String token) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-GitHub-Api-Version", "2022-11-28");
        if (token != null && !token.isBlank()) {
            headers.put("Authorization", "Bearer " + token);
        }
        return headers;
    }

    @Override
    public CompletableFuture<List<GitRepository>> search(String query, int limit) {
        return rest().getJson("/search/repositories?q=" + encode(query) + "&per_page=" + pageSize(limit))
                .thenApply(json -> json.get("items").elements().stream().map(GitHubHost::toRepository).toList());
    }

    @Override
    public CompletableFuture<Optional<String>> file(String project, String ref, String path) {
        return text("/repos/" + project + "/contents/" + encode(path).replace("%2F", "/") + "?ref=" + encode(ref), RAW);
    }

    @Override
    public CompletableFuture<Optional<String>> readme(String project, String ref) {
        return text("/repos/" + project + "/readme?ref=" + encode(ref), RAW);
    }

    @Override
    public CompletableFuture<GitRateLimit> rateLimit() {
        return rest().getJson("/rate_limit").thenApply(json -> {
            JsonNode rate = json.get("rate");
            return GitRateLimit.of(rate.get("limit").asLong(-1), rate.get("remaining").asLong(-1),
                    rate.get("reset").asLong(-1));
        });
    }

    @Override
    protected String latestReleasePath(String project) {
        return "/repos/" + project + "/releases/latest";
    }

    @Override
    protected String releasePath(String project, String tag) {
        return "/repos/" + project + "/releases/tags/" + encode(tag);
    }

    @Override
    protected String tagsPath(String project) {
        return "/repos/" + project + "/tags";
    }

    @Override
    protected GitTag toTag(JsonNode json) {
        return new GitTag(json.get("name").text(), json.get("commit").get("sha").text());
    }

    @Override
    protected GitRelease toRelease(String project, JsonNode json) {
        List<GitAsset> assets = new ArrayList<>();
        for (JsonNode asset : json.get("assets").elements()) {
            // The API address serves private repositories too; the browser address does not.
            String url = rest().uri("/repos/" + project + "/releases/assets/" + asset.get("id").text()).toString();
            assets.add(new GitAsset(asset.get("name").text(), url, asset.get("size").asLong(-1)));
        }
        return new GitRelease(json.get("name").text(), json.get("tag_name").text(), json.get("body").text(),
                json.get("published_at").text(), assets);
    }

    /**
     * Converts a repository document.
     *
     * @param json The document.
     * @return The repository.
     */
    private static GitRepository toRepository(JsonNode json) {
        return new GitRepository(json.get("full_name").text(), json.get("name").text(),
                json.get("owner").get("login").text(), json.get("description").text(),
                json.get("html_url").text(), json.get("stargazers_count").asLong(-1));
    }
}
