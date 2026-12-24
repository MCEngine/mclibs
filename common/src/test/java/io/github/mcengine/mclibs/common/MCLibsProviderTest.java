package io.github.mcengine.mclibs.common;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

class MCLibsProviderTest {

    private static final Path SOURCE = Path.of("src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java");
    private static final Pattern WORK = Pattern.compile(
            "\\bfor \\(|\\bwhile \\(|\\.stream\\(\\)|\\bsynchronized\\b|new Thread|static [^;(]*\\binstance\\b");

    @Test
    void theProviderIsOnlyAnApiFile() throws IOException {
        assertFalse(WORK.matcher(Files.readString(SOURCE)).find(),
                "MCLibsProvider only calls other classes; move the work to one of them");
    }
}
