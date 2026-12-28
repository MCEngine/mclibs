package io.github.mcengine.mclibs.api.log;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** How important an entry is, the least important first. */
public enum LogSeverity {
    /** Only for looking into a problem. */
    DEBUG,
    /** Normal. */
    INFO,
    /** Something a person may want to look at. */
    WARNING,
    /** Something failed. */
    ERROR,
    /** The plugin cannot do its job. */
    CRITICAL;

    /** {@return the name in the database} */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@return this severity and every more important one} */
    public List<LogSeverity> andAbove() {
        return Arrays.stream(values()).filter(other -> other.compareTo(this) >= 0).toList();
    }

    /**
     * @param code The name in the database.
     * @return The severity.
     */
    public static LogSeverity of(String code) {
        return valueOf(code.toUpperCase(Locale.ROOT));
    }
}
