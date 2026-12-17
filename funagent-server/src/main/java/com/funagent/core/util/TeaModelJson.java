package com.funagent.core.util;

import com.aliyun.tea.TeaModel;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 将阿里云 Tea {@link TeaModel} 序列化为可读 JSON，供日志与排障使用。
 */
public final class TeaModelJson {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TeaModelJson() {}

    /**
     * 将 {@link TeaModel} 格式化为多行缩进 JSON；{@code model} 为 null 时返回 {@code "null"}。
     * 序列化失败时不抛出受检异常，返回含 {@code serializeError} 的短 JSON 字符串。
     */
    public static String toPrettyLogString(TeaModel model) {
        if (model == null) {
            return "null";
        }
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(model.toMap());
        } catch (JsonProcessingException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage().replace("\\", "\\\\").replace("\"", "'");
            return "{\"serializeError\":\"" + msg + "\"}";
        }
    }

    /**
     * 单行 JSON，用于持久化（如 tool.meta_data）。
     *
     * @throws JsonProcessingException 序列化失败
     */
    public static String toCompactJson(TeaModel model) throws JsonProcessingException {
        if (model == null) {
            return "{}";
        }
        return MAPPER.writeValueAsString(model.toMap());
    }
}
