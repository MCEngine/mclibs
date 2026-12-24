package io.github.mcengine.mclibs.common.git.gitlab;

import io.github.mcengine.mclibs.api.git.GitAsset;
import io.github.mcengine.mclibs.api.git.GitRateLimit;
import io.github.mcengine.mclibs.api.git.GitRelease;
import io.github.mcengine.mclibs.api.git.GitRepository;
import io.github.mcengine.mclibs.api.git.GitTag;
import io.github.mcengine.mclibs.common.git.RestGitHost;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.json.JsonNode;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static io.github.mcengine.mclibs.common.http.RestClient.encode;

/**
 * GitLab, over its REST API, on gitlab.com or a self-managed server.
 *
 * <p>A project is its {@code group/project} path or its numeric id.</p>
 */
public final class GitLabHost extends RestGitHost {

    /**
     * The API of gitlab.com.
     */
    public static final String DEFAULT_BASE_URL = "https://gitlab.com/api/v4";

    /**
     * The marker before an asset path in a release link's direct address.
     */
    private static final String DOWNLOADS = "/downloads/";

    /**
     * Whether requests carry a token.
     */
    private final boolean hasToken;

    /**
     * Builds the host.
     *
     * @param transport Sends the requests.
     * @param baseUrl   The API's base URL, such as {@link #DEFAULT_BASE_URL}.
     * @param token     The access token; null or blank to read anonymously.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    public GitLabHost(HttpTransport transport, String baseUrl, String token, String userAgent) {
        super(transport, baseUrl, userAgent, hasText(token) ? Map.of("PRIVATE-TOKEN", token) : Map.of());
        this.hasToken = hasText(token);
    }

    @Override
    public CompletableFuture<List<GitRepository>> search(String query, int limit) {
        // GitLab answers its global search only to a signed-in caller.
        String path = this.hasToken
                ? "/search?scope=projects&search=" + encode(query)
                : "/projects?order_by=star_count&search=" + encode(query);
        return rest().getJson(path + "&per_page=" + pageSize(limit))
                .thenApply(json -> json.elements().stream().map(GitLabHost::toRepository).toList());
    }

    @Override
    public CompletableFuture<Optional<String>> file(String project, String ref, String path) {
        return text(projectPath(project) + "/repository/files/" + encode(path) + "/raw?ref=" + encode(ref), null);
    }

    @Override
    public CompletableFuture<Optional<String>> readme(String project, String ref) {
        return file(project, ref, "README.md");
    }

    @Override
    public CompletableFuture<GitRateLimit> rateLimit() {
        // GitLab has no rate limit endpoint; every answer carries the numbers as headers.
        return rest().get(rest().uri("/projects?per_page=1&simple=true"), "application/json")
                .thenApply(result -> GitRateLimit.of(number(result, "ratelimit-limit"),
                        number(result, "ratelimit-remaining"), number(result, "ratelimit-reset")));
    }

    @Override
    protected String latestReleasePath(String project) {
        return projectPath(project) + "/releases/permalink/latest";
    }

    @Override
    protected String releasePath(String project, String tag) {
        return projectPath(project) + "/releases/" + encode(tag);
    }

    @Override
    protected String tagsPath(String project) {
        return projectPath(project) + "/repository/tags";
    }

    @Override
    protected GitTag toTag(JsonNode json) {
        return new GitTag(json.get("name").text(), json.get("commit").get("id").text());
    }

    @Override
    protected GitRelease toRelease(String project, JsonNode json) {
        String tag = json.get("tag_name").text();
        List<GitAsset> assets = json.get("assets").get("links").elements().stream()
                .map(link -> toAsset(project, tag, link)).toList();
        return new GitRelease(json.get("name").text(), tag, json.get("description").text(),
                json.get("released_at").text(), assets);
    }

    /**
     * Converts a release link, pointing one with an asset path at the API's own
     * download address, which accepts the token.
     *
     * @param project The project.
     * @param tag     The release's tag.
     * @param link    The link document.
     * @return The asset.
     */
    private GitAsset toAsset(String project, String tag, JsonNode link) {
        String direct = link.get("direct_asset_url").text();
        // GitLab repeats an outside address here, which may hold the same word.
        int release = direct.indexOf("/-/releases/");
        int marker = release < 0 ? -1 : direct.indexOf(DOWNLOADS, release);
        String url = (marker >= 0)
                ? rest().uri(releasePath(project, tag) + direct.substring(marker)).toString()
                : link.get("url").text();
        return new GitAsset(assetName(link.get("name").text(), url), url, -1);
    }

    /**
     * Chooses an asset's file name. A link's name is free text, so the address
     * wins when only it names a jar.
     *
     * @param name The link's name.
     * @param url  The link's address.
     * @return The file name.
     */
    private static String assetName(String name, String url) {
        return (!isJar(name) && isJar(url)) ? url.substring(url.lastIndexOf('/') + 1) : name;
    }

    private static boolean isJar(String text) {
        return text.toLowerCase(Locale.ROOT).endsWith(".jar");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String projectPath(String project) {
        return "/projects/" + encode(project);
    }

    /**
     * Reads a header as a number.
     *
     * @param result The answer.
     * @param name   The header's name.
     * @return The number; -1 when absent or unreadable.
     */
    private static long number(HttpResult result, String name) {
        return JsonNode.of(result.header(name).orElse(null)).asLong(-1);
    }

    /**
     * Converts a project document.
     *
     * @param json The document.
     * @return The repository.
     */
    private static GitRepository toRepository(JsonNode json) {
        return new GitRepository(json.get("path_with_namespace").text(), json.get("name").text(),
                json.get("namespace").get("name").text(), json.get("description").text(),
                json.get("web_url").text(), json.get("star_count").asLong(-1));
    }
}
