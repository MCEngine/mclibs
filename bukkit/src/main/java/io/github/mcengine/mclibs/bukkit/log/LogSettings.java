package io.github.mcengine.mclibs.bukkit.log;

import org.bukkit.configuration.ConfigurationSection;

/**
 * The block {@code log} of the {@code config.yml}.
 *
 * @param enabled       Whether anything is recorded.
 * @param flushSeconds  How long entries wait in memory.
 * @param memoryEntries The most entries in memory.
 * @param diskEntries   The most entries on the disk while the database is away.
 * @param eventDays     After how many days an event is deleted; 0 for never.
 * @param auditDays     After how many days an entry of the audit log is deleted; 0 for never.
 */
record LogSettings(boolean enabled, int flushSeconds, int memoryEntries, int diskEntries, int eventDays, int auditDays) {

    static LogSettings of(ConfigurationSection config) {
        return new LogSettings(config.getBoolean("log.enabled", true), Math.max(1, config.getInt("log.flush_seconds", 5)),
                Math.max(100, config.getInt("log.memory_entries", 10_000)), Math.max(1000, config.getInt("log.disk_entries", 100_000)),
                Math.max(0, config.getInt("log.keep_days.events", 90)), Math.max(0, config.getInt("log.keep_days.audit", 365)));
    }

    int keepDays(boolean audit) {
        return audit ? this.auditDays : this.eventDays;
    }
}
