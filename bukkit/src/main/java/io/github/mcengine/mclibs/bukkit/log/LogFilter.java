package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.api.log.LogSeverity;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a person asks the log for.
 *
 * @param query The entries of this page and of the pages before it, which is cheap for the few that a person looks at.
 * @param page  The page, from 1.
 */
record LogFilter(LogQuery query, int page) {

    static final int ROWS = 10;
    private static final int MAX_PAGES = LogQuery.MAX_ENTRIES / ROWS;
    private static final Duration USUAL = Duration.ofDays(7);
    private static final Pattern SPAN = Pattern.compile("(\\d{1,4})([mhdw])");

    /** The filters, as they are typed. */
    static final List<String> NAMES = List.of("player:", "type:", "severity:", "since:", "server:");
    static final String PLUGIN = "plugin:";

    /**
     * Reads what was typed after {@code log events} or {@code log audit}, in any order.
     *
     * @param words   The words, such as {@code player:Steve since:30d 2}.
     * @param audit   Whether the audit log is asked for.
     * @param plugin  The only plugin whose entries may be read; null for all.
     * @param players Finds a player by name.
     * @param now     The time in milliseconds since 1970.
     * @return The filter.
     * @throws IllegalArgumentException With a message for the person, when a word makes no sense.
     */
    static LogFilter parse(List<String> words, boolean audit, String plugin, Function<String, UUID> players, long now) {
        int page = 1;
        String of = plugin;
        String type = null;
        UUID player = null;
        UUID server = null;
        LogSeverity severity = null;
        Duration since = USUAL;
        for (String word : words) {
            String value = word.substring(word.indexOf(':') + 1);
            switch (word.substring(0, word.indexOf(':') + 1).toLowerCase(Locale.ROOT)) {
                case "" -> page = page(word);
                case "player:" -> player = players.apply(value);
                case "type:" -> type = value.toLowerCase(Locale.ROOT);
                case "severity:" -> severity = severity(value);
                case "since:" -> since = span(value);
                case "server:" -> server = id(value);
                case PLUGIN -> of = plugin == null ? value : plugin;
                default -> throw new IllegalArgumentException("'" + word + "' is no filter. Use " + String.join(", ", NAMES) + " or a page.");
            }
        }
        // The clock of another server may be a little ahead.
        long to = now + Duration.ofHours(1).toMillis();
        return new LogFilter(new LogQuery(audit, now - since.toMillis(), to, of, type, player, server, severity, null, page * ROWS), page);
    }

    private static int page(String word) {
        if (!word.matches("\\d{1,3}") || Integer.parseInt(word) < 1 || Integer.parseInt(word) > MAX_PAGES) {
            throw new IllegalArgumentException("'" + word + "' is no page. Use 1 to " + MAX_PAGES + ", and a shorter time or a filter for more.");
        }
        return Integer.parseInt(word);
    }

    private static LogSeverity severity(String value) {
        return Arrays.stream(LogSeverity.values()).filter(severity -> severity.code().equalsIgnoreCase(value)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("'" + value + "' is no severity. Use debug, info, warning, error or critical."));
    }

    static Duration span(String value) {
        Matcher match = SPAN.matcher(value.toLowerCase(Locale.ROOT));
        if (!match.matches()) {
            throw new IllegalArgumentException("'" + value + "' is no time. Use one like 30m, 12h, 7d or 4w.");
        }
        long number = Long.parseLong(match.group(1));
        return switch (match.group(2)) {
            case "m" -> Duration.ofMinutes(number);
            case "h" -> Duration.ofHours(number);
            case "d" -> Duration.ofDays(number);
            default -> Duration.ofDays(7 * number);
        };
    }

    private static UUID id(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("'" + value + "' is no id of a server.", e);
        }
    }
}
