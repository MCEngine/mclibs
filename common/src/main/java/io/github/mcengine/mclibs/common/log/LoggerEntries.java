package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.regex.Pattern;

/** Puts the warnings and errors that a plugin writes to the console into its log too. */
public final class LoggerEntries extends Handler {

    private static final long REPEAT_MILLIS = 60_000;
    /** A web or database address, or an IP address. */
    private static final Pattern ADDRESS = Pattern.compile("[a-zA-Z][a-zA-Z0-9+.:-]*://\\S+|\\b\\d{1,3}(?:\\.\\d{1,3}){3}(?::\\d+)?\\b");

    private final PluginLog log;
    private final RepeatGuard repeats;

    /**
     * @param log The log of the plugin.
     */
    public LoggerEntries(PluginLog log) {
        this.log = log;
        this.repeats = new RepeatGuard(REPEAT_MILLIS, log::now);
    }

    @Override
    public void publish(LogRecord entry) {
        if (entry.getLevel().intValue() < Level.WARNING.intValue() || entry.getMessage() == null) {
            return;
        }
        boolean severe = entry.getLevel().intValue() >= Level.SEVERE.intValue();
        String message = ADDRESS.matcher(entry.getMessage()).replaceAll("(address)");
        this.repeats.pass(message).ifPresent(times -> this.log.record(
                (severe ? LogDraft.integrity("log.error") : LogDraft.operation("log.warning").severity(LogSeverity.WARNING))
                        .source("console").with("message", message)
                        .with("error", entry.getThrown() == null ? null : entry.getThrown().getClass().getSimpleName())
                        .with("repeated", times == 0 ? null : times)));
    }

    @Override
    public void flush() {
        // The queue is stored on its own.
    }

    @Override
    public void close() {
        // Nothing is open.
    }
}
