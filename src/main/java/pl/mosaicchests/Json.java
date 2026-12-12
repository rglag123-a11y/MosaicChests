package pl.mosaicchests;

import java.util.Map;
import java.util.stream.Collectors;

/** Minimal JSON writer; does not require bundling a third-party library in the plugin. */
final class Json {
    private Json() {}
    static String write(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) return quote(s);
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?> m) return m.entrySet().stream()
            .sorted(java.util.Comparator.comparing(e -> e.getKey().toString()))
            .map(e -> quote(e.getKey().toString()) + ":" + write(e.getValue()))
            .collect(Collectors.joining(",", "{", "}"));
        if (value instanceof Iterable<?> list) {
            var values = new java.util.ArrayList<String>();
            list.forEach(e -> values.add(write(e)));
            return String.join(",", values).transform(s -> "[" + s + "]");
        }
        throw new IllegalArgumentException(Messages.get("json.unsupported-json-type-0" , value.getClass()));
    }
    private static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> { if (c < 32) out.append(String.format("\\u%04x", (int)c)); else out.append(c); }
            }
        }
        return out.append('"').toString();
    }
}
