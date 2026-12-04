package dev.commanddeck.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommandTemplate {
    private static final Pattern TOKEN = Pattern.compile("<([^<>]+)>|\\{\\{([A-Za-z0-9_]+)}}");

    private CommandTemplate() {}

    public static List<String> parameterNames(String template) {
        LinkedHashMap<String, Boolean> names = new LinkedHashMap<>();
        if (template == null) return new ArrayList<>();
        Matcher matcher = TOKEN.matcher(template);
        while (matcher.find()) {
            String name = (matcher.group(1) != null ? matcher.group(1) : matcher.group(2)).trim();
            if (!name.isEmpty()) names.putIfAbsent(name, Boolean.TRUE);
        }
        return new ArrayList<>(names.keySet());
    }

    public static void synchronizeParameters(CommandEntry entry) {
        Map<String, CommandParameter> existing = new LinkedHashMap<>();
        if (entry.parameters != null) {
            for (CommandParameter parameter : entry.parameters) {
                if (parameter != null && parameter.name != null) existing.put(parameter.name, parameter);
            }
        }
        List<CommandParameter> synchronizedParameters = new ArrayList<>();
        for (String name : parameterNames(entry.template)) {
            CommandParameter parameter = existing.get(name);
            if (parameter == null) parameter = new CommandParameter(name, name, "", "", true);
            parameter.name = name;
            parameter.label = name;
            synchronizedParameters.add(parameter);
        }
        entry.parameters = synchronizedParameters;
    }

    public static String render(CommandEntry entry, Map<String, String> values) {
        if (entry.template == null) return "";
        Matcher matcher = TOKEN.matcher(entry.template);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String key = (matcher.group(1) != null ? matcher.group(1) : matcher.group(2)).trim();
            String value = values.getOrDefault(key, "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString().trim();
    }

    public static Map<String, String> defaults(CommandEntry entry) {
        Map<String, String> values = new LinkedHashMap<>();
        if (entry.parameters == null) return values;
        for (CommandParameter parameter : entry.parameters) {
            String value = parameter.lastValue == null || parameter.lastValue.isBlank()
                    ? parameter.defaultValue : parameter.lastValue;
            values.put(parameter.name, value == null ? "" : value);
        }
        return values;
    }

    public static boolean hasMissingRequired(CommandEntry entry, Map<String, String> values) {
        return entry.parameters != null && entry.parameters.stream().anyMatch(parameter ->
                parameter.required && values.getOrDefault(parameter.name, "").isBlank());
    }
}
