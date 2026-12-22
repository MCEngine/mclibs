package io.github.mcengine.mclibs.common.central;

/**
 * The central server answered with an error status.
 */
public final class CentralServerException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The HTTP status. */
    private final int status;

    /**
     * Creates the exception.
     *
     * @param method The HTTP method.
     * @param path   The requested path.
     * @param status The HTTP status.
     */
    public CentralServerException(String method, String path, int status) {
        super(method + " " + path + " failed with status " + status);
        this.status = status;
    }

    /** {@return the HTTP status} */
    public int status() {
        return this.status;
    }
}
