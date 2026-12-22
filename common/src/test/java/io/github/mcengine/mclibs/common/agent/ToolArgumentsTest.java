package io.github.mcengine.mclibs.common.agent;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolArgumentsTest {

    @Test
    void readsWhatModelsReallySend() {
        Map<String, Object> arguments = Map.of("number", 7.0, "text", " 12 ", "word", "many", "huge", "1e30");

        assertEquals(7, ToolArguments.integer(arguments, "number", 1, 0, 50));
        assertEquals(12, ToolArguments.integer(arguments, "text", 1, 0, 50));
        assertEquals(1, ToolArguments.integer(arguments, "word", 1, 0, 50));
        assertEquals(1, ToolArguments.integer(arguments, "missing", 1, 0, 50));
        assertEquals(50, ToolArguments.integer(arguments, "huge", 1, 0, 50));
        assertEquals("12", ToolArguments.text(arguments, "text"));
        assertEquals("", ToolArguments.text(arguments, "missing"));
    }
}
