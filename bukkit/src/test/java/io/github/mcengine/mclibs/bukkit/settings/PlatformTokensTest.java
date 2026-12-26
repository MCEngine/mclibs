package io.github.mcengine.mclibs.bukkit.settings;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlatformTokensTest {

    @TempDir
    Path folder;

    @BeforeEach
    void open() throws IOException {
        SettingsHome.use(SettingsHome.open(new YamlConfiguration(), this.folder));
    }

    @AfterEach
    void close() {
        SettingsHome.use(null);
    }

    @Test
    void takesTheTokenOfTheProjectBeforeTheGlobalOne() {
        assertEquals(Optional.empty(), PlatformTokens.find("github", "MCEngine/repoA"));
        PlatformTokens.save("github", "global", "wide");
        PlatformTokens.save("GitHub", "MCEngine/repoA", "narrow");
        PlatformTokens.save("github", "MCEngine/repoA.io", "dotted");

        assertEquals(Optional.of("narrow"), PlatformTokens.find("github", "mcengine/RepoA"));
        assertEquals(Optional.of("dotted"), PlatformTokens.find("github", "MCEngine/repoA.io"));
        assertEquals(Optional.of("wide"), PlatformTokens.find("github", "MCEngine/other"));
        assertEquals(Optional.of("wide"), PlatformTokens.find("github", ""));
        assertEquals(Optional.empty(), PlatformTokens.find("modrinth", "AANobbMI"));

        PlatformTokens.remove("github", "MCEngine/repoA");
        assertEquals(Optional.of("wide"), PlatformTokens.find("github", "MCEngine/repoA"));
        assertEquals(List.of(new PlatformTokens.Row("github", "global"), new PlatformTokens.Row("github", "mcengine/repoa.io")),
                PlatformTokens.all());
    }

    @Test
    void neverKeepsOrListsAReadableToken() {
        PlatformTokens.save("gitlab", "group/sub/project", "glpat-secret");
        assertFalse(SettingsHome.current().store().read("MCLibs.tokens").toString().contains("glpat-secret"));
        String shown = TokenCommand.run(null, new String[] {"token", "list"}).join();
        assertEquals("platform | type | token\ngitlab | group/sub/project | (hidden)", shown);
    }

    @Test
    void refusesNamesThatAreNone() {
        assertThrows(IllegalArgumentException.class, () -> PlatformTokens.save("git hub", "global", "x"));
        assertThrows(IllegalArgumentException.class, () -> PlatformTokens.save("github", " ", "x"));
        assertThrows(IllegalArgumentException.class, () -> PlatformTokens.save("github", "a//b", "x"));
    }
}
