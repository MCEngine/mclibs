package io.github.mcengine.mclibs.common.log;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Counts the calls of a storage. */
final class OperationStats {

    private long calls;
    private long failures;
    private long nanos;
    private long slowest;

    synchronized void add(long took, boolean failed) {
        this.calls++;
        this.nanos += took;
        this.failures += failed ? 1 : 0;
        this.slowest = Math.max(this.slowest, took);
    }

    synchronized Map<String, String> drain() {
        Map<String, String> numbers = new LinkedHashMap<>();
        if (this.calls > 0) {
            numbers.put("calls", Long.toString(this.calls));
            numbers.put("failures", Long.toString(this.failures));
            numbers.put("ms_average", millis(this.nanos / this.calls));
            numbers.put("ms_max", millis(this.slowest));
        }
        this.calls = 0;
        this.failures = 0;
        this.nanos = 0;
        this.slowest = 0;
        return numbers;
    }

    private static String millis(long nanos) {
        return String.format(Locale.ROOT, "%.1f", nanos / 1e6);
    }
}
