package io.github.mcengine.mclibs.api.git;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GitAddressTest {

    @Test
    void readsRepositoriesOfBothPlatforms() {
        assertEquals(Optional.of(new GitAddress(GitPlatform.GITHUB, "o/r.x")), GitAddress.parse("https://github.com/o/r.x"));
        assertEquals(Optional.of(new GitAddress(GitPlatform.GITHUB, "o/r")), GitAddress.parse(" https://github.com/o/r.git "));
        assertEquals(Optional.of(new GitAddress(GitPlatform.GITLAB, "g/sub/p")), GitAddress.parse("https://gitlab.com/g/sub/p/"));
    }

    @Test
    void refusesEverythingElse() {
        for (String url : new String[] {null, "", "not a url", "http://github.com/o/r", "https://github.com/o",
                "https://github.com/o/r/tree/x", "https://github.com.evil.test/o/r", "https://docs.test/o/r"}) {
            assertEquals(Optional.empty(), GitAddress.parse(url), url);
        }
    }

    @Test
    void writesThePage() {
        assertEquals("https://gitlab.com/g/p", new GitAddress(GitPlatform.GITLAB, "g/p").url());
    }
}
