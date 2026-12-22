package io.github.mcengine.mclibs.common.text;

/**
 * Turns an error into one line a person can read.
 */
public final class ErrorText {

    private ErrorText() {
    }

    /**
     * Describes the root cause of an error.
     *
     * @param error The error, often a wrapper from a future.
     * @return The root cause's message, or its class name when it has none.
     */
    public static String of(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
    }
}
