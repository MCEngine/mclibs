package io.github.mcengine.mclibs.common.settings;

/** The settings could not be read or saved. */
public final class SettingsStoreException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message What failed.
     * @param cause   Why.
     */
    public SettingsStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
