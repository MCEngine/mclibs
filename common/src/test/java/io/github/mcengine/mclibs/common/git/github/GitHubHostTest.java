package io.github.mcengine.mclibs.common.git.github;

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
 * Checks the GitHub paths, headers and documents.
 */
class GitHubHostTest {

    private static final String API = "https://api.github.com";

    private final FakeGitServer server = new FakeGitServer();

    private final GitHost host = new GitHubHost(this.server, API, "fake", "tests");

    @Test
    void readsReleases() {
        String release = "{\"name\":\"One\",\"tag_name\":\"v1/a\",\"body\":\"notes\",\"published_at\":\"2026-01-01T00:00:00Z\","
                + "\"assets\":[{\"id\":7,\"name\":\"a.jar\",\"size\":3}]}";
        this.server.on(API + "/repos/o/r/releases/latest", release).on(API + "/repos/o/r/releases/tags/v1%2Fa", release);
        GitRelease expected = new GitRelease("One", "v1/a", "notes", "2026-01-01T00:00:00Z",
                List.of(new GitAsset("a.jar", API + "/repos/o/r/releases/assets/7", 3)));

        assertEquals(Optional.of(expected), this.host.latestRelease("o/r").join());
        assertEquals(Optional.of(expected), this.host.release("o/r", "v1/a").join());
        assertEquals(Optional.empty(), this.host.latestRelease("o/none").join());
    }

    @Test
    void readsEveryPageOfTags() {
        String next = API + "/repositories/1/tags?per_page=100&page=2";
        this.server.on(API + "/repos/o/r/tags?per_page=100", "[{\"name\":\"v1.9.0\",\"commit\":{\"sha\":\"a\"}}]",
                        Map.of("link", List.of("<" + API + "/x?page=1>; rel=\"prev\", <" + next + ">; rel=\"next\"")))
                .on(next, "[{\"name\":\"v1.10.0\",\"commit\":{\"sha\":\"b\"}}]");

        assertEquals(List.of(new GitTag("v1.9.0", "a"), new GitTag("v1.10.0", "b")), this.host.tags("o/r").join());
    }

    @Test
    void readsFiles() {
        this.server.on(API + "/repos/o/r/contents/src/a%20b.yml?ref=v1", "text").on(API + "/repos/o/r/readme?ref=v1", "readme");

        assertEquals(Optional.of("text"), this.host.file("o/r", "v1", "src/a b.yml").join());
        assertEquals(Optional.of("readme"), this.host.readme("o/r", "v1").join());
        assertEquals(Optional.empty(), this.host.file("o/r", "v1", "none").join());
        assertEquals("application/vnd.github.raw", this.server.calls().getFirst().headers().get("Accept"));
    }

    @Test
    void searchesAndReadsTheRateLimit() {
        this.server.on(API + "/search/repositories?q=eco%20topic%3Aminecraft-plugin&per_page=100",
                        "{\"items\":[{\"full_name\":\"o/r\",\"name\":\"r\",\"owner\":{\"login\":\"o\"},\"description\":null,"
                                + "\"html_url\":\"https://github.com/o/r\",\"stargazers_count\":5}]}")
                .on(API + "/rate_limit", "{\"rate\":{\"limit\":60,\"remaining\":59,\"reset\":10}}");

        assertEquals(List.of(new GitRepository("o/r", "r", "o", "", "https://github.com/o/r", 5)),
                this.host.search("eco topic:minecraft-plugin", 500).join());
        assertEquals(new GitRateLimit(60, 59, Instant.ofEpochSecond(10)), this.host.rateLimit().join());
    }

    @Test
    void sendsTheTokenToGitHubOnly() {
        this.server.on(API + "/a", "x").on("https://elsewhere.test/a", "x");

        this.host.download(API + "/a").join();
        this.host.download("https://elsewhere.test/a").join();

        assertEquals("Bearer fake", this.server.calls().get(0).headers().get("Authorization"));
        assertFalse(this.server.calls().get(1).headers().containsKey("Authorization"));
    }
}
