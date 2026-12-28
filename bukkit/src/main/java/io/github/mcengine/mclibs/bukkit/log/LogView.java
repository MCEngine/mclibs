package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.log.LogHealth;
import org.bukkit.ChatColor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Writes entries for a person. */
final class LogView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private LogView() {
    }

    /**
     * Writes an entry on one line.
     *
     * @param entry      The entry.
     * @param withPlugin Whether it names the plugin.
     * @return The line, without colours.
     */
    static String line(LogEntry entry, boolean withPlugin) {
        List<String> details = new ArrayList<>();
        if (entry.playerId() != null && !entry.attributes().containsKey("player")) {
            details.add("player " + entry.playerId());
        }
        entry.attributes().forEach((name, value) -> details.add(name + " " + ChatColor.stripColor(value)));
        return TIME.format(Instant.ofEpochMilli(entry.occurredAt())) + ' ' + (withPlugin ? entry.plugin() + ' ' : "") + entry.type()
                + (entry.severity().compareTo(LogSeverity.INFO) > 0 ? " (" + entry.severity().code() + ')' : "")
                + by(entry.actor()) + (details.isEmpty() ? "" : ": " + String.join(", ", details));
    }

    private static String by(LogActor actor) {
        if (actor.type().equals(LogActor.SERVER.type())) {
            return "";
        }
        String who = actor.name() != null ? actor.name() : actor.id() == null ? "" : actor.id().toString();
        return " by " + (actor.type().equals("player") && !who.isEmpty() ? who : (actor.type().replace('_', ' ') + ' ' + who).trim());
    }

    static ChatColor color(LogEntry entry) {
        return switch (entry.severity()) {
            case DEBUG -> ChatColor.DARK_GRAY;
            case INFO -> ChatColor.GRAY;
            case WARNING -> ChatColor.YELLOW;
            case ERROR, CRITICAL -> ChatColor.RED;
        };
    }

    static List<String> health(LogHealth health, String serverId) {
        return List.of("This server is " + serverId + '.',
                "Recorded " + health.recorded() + ", stored " + health.stored() + ", waiting " + health.inMemory() + " in memory and "
                        + health.onDisk() + " on the disk, dropped " + health.dropped() + ", refused " + health.refused() + '.',
                health.storedAt() == 0 ? "The database took nothing yet." : "The database last took some at "
                        + TIME.format(Instant.ofEpochMilli(health.storedAt())) + '.',
                health.lastError() == null ? "No problem." : "Last problem: " + health.lastError());
    }
}
