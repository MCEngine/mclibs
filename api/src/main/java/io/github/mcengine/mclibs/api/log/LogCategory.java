package io.github.mcengine.mclibs.api.log;

import java.util.Locale;

/** What an entry is about. The audit log holds {@link #AUDIT}, the event log everything else. */
public enum LogCategory {
    /** What players do. */
    ACTIVITY,
    /** How the plugin works. */
    OPERATION,
    /** Something that may have lost or damaged data. */
    INTEGRITY,
    /** Who changed what. */
    AUDIT;

    /** {@return the name in the database} */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param code The name in the database.
     * @return The category.
     */
    public static LogCategory of(String code) {
        return valueOf(code.toUpperCase(Locale.ROOT));
    }
}
