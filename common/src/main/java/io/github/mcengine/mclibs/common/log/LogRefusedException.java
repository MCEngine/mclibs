package io.github.mcengine.mclibs.common.log;

/** The database understood entries and will never take them, so sending them again does not help. */
public final class LogRefusedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message Why.
     * @param cause   What the database said, or null.
     */
    public LogRefusedException(String message, Throwable cause) {
        super(message, cause);
    }
}
