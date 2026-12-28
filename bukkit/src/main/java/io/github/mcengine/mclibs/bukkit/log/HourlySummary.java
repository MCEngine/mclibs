package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.log.LogDraft;
import org.bukkit.plugin.Plugin;

import java.lang.management.ManagementFactory;
import java.util.Map;

/** Records once an hour how the server, the storage of each plugin and the log itself do. */
final class HourlySummary {

    private static final long MEGABYTE = 1024 * 1024;

    private HourlySummary() {
    }

    static void record(Plugin mclibs, LogHome home) {
        PluginLogs.all().forEach(log -> {
            Map<String, String> numbers = log.drainStorageStats();
            if (!numbers.isEmpty()) {
                LogDraft used = LogDraft.operation("storage.used").source("storage");
                numbers.forEach(used::with);
                log.record(used);
            }
        });
        Runtime java = Runtime.getRuntime();
        PluginLogs.of(mclibs).record(LogDraft.operation("server.health").source("server")
                .with("players", mclibs.getServer().getOnlinePlayers().size())
                .with("memory_used_mb", (java.totalMemory() - java.freeMemory()) / MEGABYTE).with("memory_max_mb", java.maxMemory() / MEGABYTE)
                .with("uptime_minutes", ManagementFactory.getRuntimeMXBean().getUptime() / 60_000));
        Map<String, Integer> lost = home.queue().takeDropped();
        if (!lost.isEmpty()) {
            PluginLogs.of(mclibs).record(LogDraft.integrity("log.dropped").severity(LogSeverity.ERROR).source("log")
                    .with("entries", lost.values().stream().mapToInt(Integer::intValue).sum()).with("types", lost));
        }
    }
}
