package io.github.mcengine.mclibs.bukkit.settings;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Shows the settings of a plugin as text. A credential shows only whether it is set. */
final class SettingsView {

    private static final int SHOWN_CHARACTERS = 80;
    private static final int SHOWN_COMMENT = 160;

    /** So many settings are shown at once. */
    private static final int UNFOLDED = 100;
    /** A block with no more settings than this is always shown. */
    private static final int SMALL = 10;

    private SettingsView() {
    }

    /** {@return one line for each setting at or below a path; all of them, shortened, when it is empty} */
    static String show(PluginSettings settings, String path) {
        FileConfiguration saved = settings.saved();
        Set<String> folded = folded(saved, path);
        String lines = saved.getKeys(true).stream()
                .filter(key -> path.isEmpty() || key.equals(path) || key.startsWith(path + '.'))
                .filter(key -> folded.stream().noneMatch(block -> key.startsWith(block + '.')))
                .filter(key -> !(saved.get(key) instanceof ConfigurationSection block) || !block.getKeys(false).isEmpty())
                .map(key -> folded.contains(key) ? fold(key, saved) : line(key, saved.get(key), settings.defaults(), !path.isEmpty()))
                .collect(Collectors.joining("\n"));
        return lines.isEmpty() ? "There is no setting '" + path + "'." : lines;
    }

    /** {@return the blocks to name only, because all of them together are too long to read} */
    private static Set<String> folded(FileConfiguration saved, String path) {
        ConfigurationSection block = path.isEmpty() ? saved : saved.getConfigurationSection(path);
        if (block == null || block.getKeys(true).size() <= UNFOLDED) {
            return Set.of();
        }
        return block.getKeys(false).stream()
                .filter(key -> block.getConfigurationSection(key) != null && block.getConfigurationSection(key).getKeys(true).size() > SMALL)
                .map(key -> path.isEmpty() ? key : path + '.' + key).collect(Collectors.toSet());
    }

    private static String fold(String path, FileConfiguration saved) {
        return path + ": " + saved.getConfigurationSection(path).getKeys(false).size() + " entries. Read this path to see them.";
    }

    private static String line(String path, Object value, FileConfiguration defaults, boolean full) {
        // The line of a banner says nothing.
        String about = defaults.getComments(path).stream().filter(Objects::nonNull).map(String::trim)
                .filter(text -> text.chars().anyMatch(Character::isLetter)).collect(Collectors.joining(" "));
        if (!full && about.length() > SHOWN_COMMENT) {
            about = about.substring(0, SHOWN_COMMENT) + "...";
        }
        String comment = about.isEmpty() ? "" : "  # " + about;
        if (value instanceof ConfigurationSection) {
            return path + ":" + comment;
        }
        if (SettingValues.isSecret(path) && value instanceof String text) {
            // A default such as "global" is no secret, and tells the AI what counts.
            String shown = text.isEmpty() ? "not set" : value.equals(defaults.get(path)) ? text + " (default)" : "set, hidden";
            return path + " = " + shown + comment;
        }
        String json = SettingValues.toJson(value);
        return path + " = " + (full || json.length() <= SHOWN_CHARACTERS ? json : json.substring(0, SHOWN_CHARACTERS) + "...") + comment;
    }
}
