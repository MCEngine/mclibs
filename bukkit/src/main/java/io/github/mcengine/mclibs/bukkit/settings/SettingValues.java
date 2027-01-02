package io.github.mcengine.mclibs.bukkit.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Turns settings into JSON and back, and tells which ones are secret. */
final class SettingValues {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();
    private static final Set<String> SECRET_NAMES = Set.of("token", "password", "secret", "key", "api_key",
            "mccentral_server_api_key", "uri", "connection_string", "webhook", "webhook_url");

    private SettingValues() {
    }

    /**
     * Tells whether a setting holds a credential, which the AI must never see. A MongoDB address counts,
     * because it holds the password.
     */
    static boolean isSecret(String path) {
        return SECRET_NAMES.contains(path.substring(path.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    }

    static String toJson(Object value) {
        return GSON.toJson(plain(value));
    }

    static Object fromJson(String json) {
        return java(JsonParser.parseString(json));
    }

    /** Sections become maps, which both JSON and {@link ConfigurationSection#createSection} take. */
    static Object plain(Object value) {
        return switch (value) {
            case ConfigurationSection section -> plain(section.getValues(false));
            case Map<?, ?> map -> {
                Map<String, Object> copy = new LinkedHashMap<>();
                map.forEach((key, entry) -> copy.put(String.valueOf(key), plain(entry)));
                yield copy;
            }
            case List<?> list -> list.stream().map(SettingValues::plain).toList();
            case null -> null;
            default -> value;
        };
    }

    private static Object java(JsonElement json) {
        if (json instanceof JsonNull) {
            return null;
        }
        if (json.isJsonObject()) {
            Map<String, Object> map = new LinkedHashMap<>();
            json.getAsJsonObject().entrySet().forEach(entry -> map.put(entry.getKey(), java(entry.getValue())));
            return map;
        }
        if (json.isJsonArray()) {
            List<Object> list = new ArrayList<>();
            json.getAsJsonArray().forEach(entry -> list.add(java(entry)));
            return list;
        }
        JsonPrimitive value = json.getAsJsonPrimitive();
        if (value.isBoolean()) {
            return value.getAsBoolean();
        }
        return value.isNumber() ? number(value.getAsBigDecimal()) : value.getAsString();
    }

    /** Whole numbers stay whole, as YAML reads them: 5, not 5.0. */
    private static Object number(BigDecimal number) {
        try {
            long whole = number.longValueExact();
            if (whole == (int) whole) {
                return (int) whole;
            }
            return whole;
        } catch (ArithmeticException e) {
            return number.doubleValue();
        }
    }

    /**
     * Fits a value to the kind of the default, because the AI and a person may send 5 as "5".
     *
     * @param value    What was asked for.
     * @param standard The default; null when there is none.
     * @return The value to save.
     * @throws IllegalArgumentException When it does not fit.
     */
    static Object fit(Object value, Object standard) {
        if (value == null) {
            throw new IllegalArgumentException("A value is missing.");
        }
        if (standard instanceof String) {
            if (value instanceof Map || value instanceof List) {
                throw new IllegalArgumentException("This setting is a text.");
            }
            return value.toString();
        }
        Object parsed = value instanceof String text ? parse(text, standard == null) : java(GSON.toJsonTree(plain(value)));
        boolean fits = switch (standard) {
            case null -> true;
            case Boolean ignored -> parsed instanceof Boolean;
            case Integer ignored -> parsed instanceof Integer;
            case Number ignored -> parsed instanceof Number;
            case List<?> ignored -> parsed instanceof List;
            case ConfigurationSection ignored -> parsed instanceof Map;
            default -> true;
        };
        if (!fits) {
            throw new IllegalArgumentException("This setting is " + switch (standard) {
                case Boolean ignored -> "true or false.";
                case Integer ignored -> "a whole number.";
                case Number ignored -> "a number.";
                case List<?> ignored -> "a list, such as [\"a\", \"b\"].";
                default -> "a block, given as a JSON object.";
            });
        }
        return parsed;
    }

    private static Object parse(String text, boolean orText) {
        // Blank text would read as JSON null, which is no value at all.
        if (text.isBlank() && orText) {
            return text;
        }
        try {
            return fromJson(text);
        } catch (RuntimeException e) {
            if (orText) {
                return text;
            }
            throw new IllegalArgumentException("The value does not fit this setting.", e);
        }
    }
}
