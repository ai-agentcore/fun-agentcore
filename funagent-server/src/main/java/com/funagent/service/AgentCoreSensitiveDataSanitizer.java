package com.funagent.service;

import com.aliyun.tea.TeaModel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Temporary response projection used until the public FunAgent DTOs replace SDK response types. */
public final class AgentCoreSensitiveDataSanitizer {

    private AgentCoreSensitiveDataSanitizer() {}

    public static Object sanitize(Object value, Set<String> excludedKeys) {
        if (value == null) {
            return null;
        }
        if (value instanceof TeaModel) {
            return sanitize(((TeaModel) value).toMap(), excludedKeys);
        }
        if (value instanceof Map) {
            Map<?, ?> source = (Map<?, ?>) value;
            Map<Object, Object> sanitized = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : source.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (!containsIgnoreCase(excludedKeys, key)) {
                    sanitized.put(entry.getKey(), sanitize(entry.getValue(), excludedKeys));
                }
            }
            return sanitized;
        }
        if (value instanceof Collection) {
            List<Object> sanitized = new ArrayList<>();
            for (Object item : (Collection<?>) value) {
                sanitized.add(sanitize(item, excludedKeys));
            }
            return sanitized;
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> sanitizeList(
            Collection<?> values, Set<String> excludedKeys) {
        return (List<Object>) sanitize(values, excludedKeys);
    }

    private static boolean containsIgnoreCase(Set<String> values, String candidate) {
        for (String value : values) {
            if (value.equalsIgnoreCase(candidate)) {
                return true;
            }
        }
        return false;
    }
}
