package dev.commanddeck.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommandTemplate {
    private static final Pattern TOKEN = Pattern.compile("\\{\\{([a-zA-Z0-9_]+)}}");

    private CommandTemplate() {}

    public static String render(CommandEntry entry, Map<String, String> values) {
        Matcher matcher = TOKEN.matcher(entry.template);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = values.getOrDefault(key, "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString().trim();
    }

    public static Map<String, String> defaults(CommandEntry entry) {
        Map<String, String> values = new LinkedHashMap<>();
        for (CommandParameter parameter : entry.parameters) {
            String value = parameter.lastValue == null || parameter.lastValue.isBlank()
                    ? parameter.defaultValue : parameter.lastValue;
            values.put(parameter.name, value == null ? "" : value);
        }
        return values;
    }

    public static boolean hasMissingRequired(CommandEntry entry, Map<String, String> values) {
        return entry.parameters.stream().anyMatch(parameter ->
                parameter.required && values.getOrDefault(parameter.name, "").isBlank());
    }
}
