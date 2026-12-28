package io.github.mcengine.mclibs.common.log;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.LongSupplier;

/** Lets the same thing through once in a while, so a failure that repeats does not fill the log. */
public final class RepeatGuard {

    private static final int MAX_KEYS = 1000;

    private static final class Window {
        private long since;
        private long repeated;
    }

    private final long millis;
    private final LongSupplier clock;
    private final Map<String, Window> windows = new LinkedHashMap<>();

    /**
     * @param millis How long the same thing is held back.
     * @param clock  The time in milliseconds.
     */
    public RepeatGuard(long millis, LongSupplier clock) {
        this.millis = millis;
        this.clock = clock;
    }

    /**
     * @param key What happened.
     * @return How often it was held back before, or empty when it is held back now.
     */
    public synchronized OptionalLong pass(String key) {
        long now = this.clock.getAsLong();
        Window window = this.windows.get(key);
        if (window != null && now - window.since < this.millis) {
            window.repeated++;
            return OptionalLong.empty();
        }
        long repeated = window == null ? 0 : window.repeated;
        if (window == null) {
            if (this.windows.size() >= MAX_KEYS) {
                this.windows.remove(this.windows.keySet().iterator().next());
            }
            window = new Window();
            this.windows.put(key, window);
        }
        window.since = now;
        window.repeated = 0;
        return OptionalLong.of(repeated);
    }
}
