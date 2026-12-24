package io.github.mcengine.mclibs.common.git.gitlab;

import io.github.mcengine.mclibs.api.git.GitAsset;
import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitRateLimit;
import io.github.mcengine.mclibs.api.git.GitRelease;
import io.github.mcengine.mclibs.api.git.GitRepository;
import io.github.mcengine.mclibs.api.git.GitTag;
import io.github.mcengine.mclibs.common.git.FakeGitServer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks the GitLab paths, headers and documents.
 */
class GitLabHostTest {

    private static final String API = "https://gitlab.com/api/v4";

    private final FakeGitServer server = new FakeGitServer();

    private final GitHost host = new GitLabHost(this.server, API, "fake", "tests");

    @Test
    void readsReleasesAndNamesTheirAssets() {
        String release = "{\"name\":\"One\",\"tag_name\":\"v1\",\"description\":\"notes\",\"released_at\":\"2026-01-01T00:00:00Z\","
                + "\"assets\":{\"links\":["
                + "{\"name\":\"The plugin\",\"url\":\"https://x.test/p\",\"direct_asset_url\":\"https://gitlab.com/g/p/-/releases/v1/downloads/bin/p.jar\"},"
                + "{\"name\":\"other.jar\",\"url\":\"https://x.test/other.jar\"}]}}";
        this.server.on(API + "/projects/g%2Fp/releases/permalink/latest", release).on(API + "/projects/g%2Fp/releases/v1", release);
        GitRelease expected = new GitRelease("One", "v1", "notes", "2026-01-01T00:00:00Z", List.of(
                new GitAsset("p.jar", API + "/projects/g%2Fp/releases/v1/downloads/bin/p.jar", -1),
                new GitAsset("other.jar", "https://x.test/other.jar", -1)));

        assertEquals(Optional.of(expected), this.host.latestRelease("g/p").join());
        assertEquals(Optional.of(expected), this.host.release("g/p", "v1").join());
        assertEquals(Optional.empty(), this.host.release("g/p", "v2").join());
    }

    @Test
    void readsTagsAndFiles() {
        this.server.on(API + "/projects/g%2Fp/repository/tags?per_page=100", "[{\"name\":\"v1\",\"commit\":{\"id\":\"a\"}}]")
                .on(API + "/projects/g%2Fp/repository/files/src%2Fa.yml/raw?ref=v1", "text")
                .on(API + "/projects/g%2Fp/repository/files/README.md/raw?ref=v1", "readme");

        assertEquals(List.of(new GitTag("v1", "a")), this.host.tags("g/p").join());
        assertEquals(Optional.of("text"), this.host.file("g/p", "v1", "src/a.yml").join());
        assertEquals(Optional.of("readme"), this.host.readme("g/p", "v1").join());
        assertEquals("fake", this.server.calls().getFirst().headers().get("PRIVATE-TOKEN"));
    }

    @Test
    void searchesGloballyOnlyWithAToken() {
        String project = "[{\"path_with_namespace\":\"g/p\",\"name\":\"p\",\"namespace\":{\"name\":\"g\"},\"description\":\"d\","
                + "\"web_url\":\"https://gitlab.com/g/p\",\"star_count\":2}]";
        this.server.on(API + "/search?scope=projects&search=eco&per_page=5", project)
                .on(API + "/projects?order_by=star_count&search=eco&per_page=5", project);
        List<GitRepository> expected = List.of(new GitRepository("g/p", "p", "g", "d", "https://gitlab.com/g/p", 2));

        assertEquals(expected, this.host.search("eco", 5).join());
        assertEquals(expected, new GitLabHost(this.server, API, " ", "tests").search("eco", 5).join());
        assertFalse(this.server.calls().getLast().headers().containsKey("PRIVATE-TOKEN"));
    }

    @Test
    void readsTheRateLimitFromHeaders() {
        String address = API + "/projects?per_page=1&simple=true";
        this.server.on(address, "[]", Map.of("ratelimit-limit", List.of("2000"), "ratelimit-remaining", List.of("1999"),
                "ratelimit-reset", List.of("10")));
        assertEquals(new GitRateLimit(2000, 1999, Instant.ofEpochSecond(10)), this.host.rateLimit().join());

        this.server.on(address, "[]");
        assertEquals(new GitRateLimit(-1, -1, null), this.host.rateLimit().join());
    }
}
