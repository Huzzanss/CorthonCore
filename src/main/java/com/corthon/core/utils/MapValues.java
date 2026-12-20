package com.corthon.core.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Safe readers for values inside YAML maps (for example, entries in a list in config.yml).
 */
public final class MapValues {

    private MapValues() {
    }

    public static String str(Map<?, ?> map, String key, String def) {
        Object value = map.get(key);
        return value == null ? def : String.valueOf(value);
    }

    public static int intValue(Map<?, ?> map, String key, int def) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(String.valueOf(value).trim());
            } catch (NumberFormatException ignored) {
                // fall back to default
            }
        }
        return def;
    }

    public static double doubleValue(Map<?, ?> map, String key, double def) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value).trim());
            } catch (NumberFormatException ignored) {
                // fall back to default
            }
        }
        return def;
    }

    public static List<String> strList(Map<?, ?> map, String key) {
        List<String> out = new ArrayList<>();
        Object value = map.get(key);
        if (value instanceof List<?> list) {
            for (Object item : list) {
                out.add(String.valueOf(item));
            }
        }
        return out;
    }
}
