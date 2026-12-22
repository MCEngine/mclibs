package io.github.mcengine.mclibs.common.agent;

import java.util.Map;

/**
 * Reads the arguments an AI passed to a tool. Models send numbers as text and
 * leave arguments out, so nothing here throws.
 */
public final class ToolArguments {

    private ToolArguments() {
    }

    /**
     * Reads a text argument.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The trimmed text, empty when it is missing.
     */
    public static String text(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        return value == null ? "" : value.toString().trim();
    }

    /**
     * Reads a whole number.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @param fallback  The value when it is missing or not a number.
     * @param min       The lowest value returned.
     * @param max       The highest value returned.
     * @return The number, held between {@code min} and {@code max}.
     */
    public static int integer(Map<String, Object> arguments, String name, int fallback, int min, int max) {
        double parsed;
        try {
            parsed = Double.parseDouble(text(arguments, name));
        } catch (NumberFormatException e) {
            parsed = fallback;
        }
        return Math.clamp((long) parsed, min, max);
    }
}
