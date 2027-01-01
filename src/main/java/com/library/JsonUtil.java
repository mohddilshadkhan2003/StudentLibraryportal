package com.library;

import java.util.Map;

public final class JsonUtil {
    private JsonUtil() {}

    public static String stringify(Object value) {
        if (value == null) return "null";
        if (value instanceof String text) return quote(text);
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?> map) {
            StringBuilder json = new StringBuilder("{");
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (json.length() > 1) json.append(',');
                json.append(quote(String.valueOf(entry.getKey()))).append(':')
                        .append(stringify(entry.getValue()));
            }
            return json.append('}').toString();
        }
        if (value instanceof Iterable<?> values) {
            StringBuilder json = new StringBuilder("[");
            for (Object item : values) {
                if (json.length() > 1) json.append(',');
                json.append(stringify(item));
            }
            return json.append(']').toString();
        }
        throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass().getName());
    }

    private static String quote(String text) {
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (character < 0x20) json.append(String.format("\\u%04x", (int) character));
                    else json.append(character);
                }
            }
        }
        return json.append('"').toString();
    }
}
