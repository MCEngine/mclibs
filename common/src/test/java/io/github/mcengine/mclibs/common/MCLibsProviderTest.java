package io.github.mcengine.mclibs.common;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

class MCLibsProviderTest {

    private static final Path FOLDER = Path.of("src/main/java/io/github/mcengine/mclibs/common");
    private static final Pattern WORK = Pattern.compile(
            "\\bfor \\(|\\bwhile \\(|\\.stream\\(\\)|\\bsynchronized\\b|new Thread|static [^;(]*\\binstance\\b");

    @ParameterizedTest
    @ValueSource(strings = {"MCLibsProvider", "MCLibsGitProvider"})
    void theProviderIsOnlyAnApiFile(String name) throws IOException {
        assertFalse(WORK.matcher(Files.readString(FOLDER.resolve(name + ".java"))).find(),
                name + " only calls other classes; move the work to one of them");
    }
}
