package io.github.mcengine.mclibs.common.git;

import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitPlatform;
import io.github.mcengine.mclibs.api.git.VersionCheck;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionTagsTest {

    private final FakeGitServer server = new FakeGitServer()
            .on("https://api.github.com/repos/o/r/tags?per_page=100", """
                    [{"name":"v1.9.0"},{"name":"nightly"},{"name":"v2.0.0-beta"},{"name":"v1.10.0"}]""")
            .on("https://gitlab.com/api/v4/projects/g%2Fp/repository/tags?per_page=100", "[{\"name\":\"0.3.0\"}]");

    private final GitHost gitHub = GitHosts.cloud(GitPlatform.GITHUB, this.server, null, "tests");
    private final GitHost gitLab = GitHosts.cloud(GitPlatform.GITLAB, this.server, null, "tests");

    @Test
    void comparesWithTheHighestFinishedVersion() {
        assertEquals(new VersionCheck("1.9.0", Optional.of("1.10.0"), true), VersionTags.check(this.gitHub, "o/r", "1.9.0").join());
        assertEquals(new VersionCheck("1.10.0", Optional.of("1.10.0"), false), VersionTags.check(this.gitHub, "o/r", "1.10.0").join());
        assertEquals(new VersionCheck("2.0.0", Optional.of("1.10.0"), false), VersionTags.check(this.gitHub, "o/r", "2.0.0").join());
        assertEquals(new VersionCheck("0.2.9", Optional.of("0.3.0"), true), VersionTags.check(this.gitLab, "g/p", "0.2.9").join());
    }

    @Test
    void findsNothingInAHiddenRepository() {
        assertEquals(new VersionCheck("1.0.0", Optional.empty(), false), VersionTags.check(this.gitHub, "o/private", "1.0.0").join());
    }
}
