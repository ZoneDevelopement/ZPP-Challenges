package dev.nandi0813.zppchallenges.config;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One YAML map such as { TYPE: MAX_HEALTH, PERCENT: 50 }. A wrong or missing value throws IllegalArgumentException. */
public record Params(Map<?, ?> values) {

    public String text(String key) {
        Object value = values.get(key);
        if (value == null) throw new IllegalArgumentException(key + " is missing");
        return String.valueOf(value);
    }

    public String upper(String key, String fallback) {
        return (values.get(key) == null ? fallback : text(key)).toUpperCase(Locale.ROOT);
    }

    public double number(String key, double min, double max) {
        if (!(values.get(key) instanceof Number number)) throw new IllegalArgumentException(key + " must be a number");
        double value = number.doubleValue();
        if (!(value >= min && value <= max)) throw new IllegalArgumentException(key + " must be " + min + " to " + max);
        return value;
    }

    public int whole(String key, int min, int max) {
        return (int) number(key, min, max);
    }

    public List<String> list(String key) {
        if (!(values.get(key) instanceof List<?> list) || list.isEmpty())
            throw new IllegalArgumentException(key + " must be a list");
        return list.stream().map(entry -> String.valueOf(entry).toUpperCase(Locale.ROOT)).toList();
    }
}
