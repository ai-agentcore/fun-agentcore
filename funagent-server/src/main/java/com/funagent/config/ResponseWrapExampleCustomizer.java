package com.funagent.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomiser;
import org.springframework.stereotype.Component;

/**
 * 为统一包装的 200 响应生成 Example Value：根据 data 的 Schema（含 $ref 解析）生成默认示例，
 * 使 Swagger 中 Example Value 展示为接口返回结构的实例，而非空对象或 string。
 */
@Component
public class ResponseWrapExampleCustomizer implements OpenApiCustomiser {

    private static final String REF_PREFIX = "#/components/schemas/";

    @Override
    public void customise(OpenAPI openApi) {
        Components components = openApi.getComponents();
        if (components == null || components.getSchemas() == null) {
            return;
        }
        if (openApi.getPaths() == null) {
            return;
        }
        openApi.getPaths().forEach((path, pathItem) -> {
            for (Operation op : new Operation[]{
                    pathItem.getGet(), pathItem.getPost(), pathItem.getPut(),
                    pathItem.getDelete(), pathItem.getPatch(), pathItem.getHead(), pathItem.getOptions()}) {
                if (op != null && op.getResponses() != null) {
                    fillWrappedExample(op.getResponses(), components);
                }
            }
        });
    }

    private void fillWrappedExample(ApiResponses responses, Components components) {
        ApiResponse ok = responses.get("200");
        if (ok == null || ok.getContent() == null) {
            return;
        }
        for (MediaType mediaType : ok.getContent().values()) {
            Schema<?> schema = mediaType.getSchema();
            if (schema == null || schema.getProperties() == null) {
                continue;
            }
            if (!isWrappedResponse(schema)) {
                continue;
            }
            Schema<?> dataSchema = (Schema<?>) schema.getProperties().get("data");
            if (dataSchema == null) {
                continue;
            }
            Object dataExample = buildExampleFromSchema(dataSchema, components, new HashSet<String>());
            Map<String, Object> example = new LinkedHashMap<>();
            example.put("code", "200");
            example.put("data", dataExample != null ? dataExample : new LinkedHashMap<String, Object>());
            example.put("httpStatusCode", "200");
            example.put("requestId", "E8B6F1234567890ABCDEF");
            example.put("successResponse", true);
            mediaType.setExample(example);
        }
    }

    @SuppressWarnings("rawtypes")
    private boolean isWrappedResponse(Schema<?> schema) {
        Map<String, Schema> props = schema.getProperties();
        return props != null
                && props.containsKey("code")
                && props.containsKey("data")
                && props.containsKey("successResponse");
    }

    /**
     * 根据 Schema 结构生成示例：优先用 schema.example，否则解析 $ref 或按 properties/type 生成默认值。
     */
    @SuppressWarnings("rawtypes")
    private Object buildExampleFromSchema(Schema<?> schema, Components components, Set<String> visitedRefs) {
        if (schema == null) {
            return null;
        }
        if (schema.getExample() != null) {
            return schema.getExample();
        }
        String ref = schema.get$ref();
        if (ref != null && ref.startsWith(REF_PREFIX)) {
            String name = ref.substring(REF_PREFIX.length());
            if (visitedRefs.contains(name)) {
                return new LinkedHashMap<String, Object>();
            }
            visitedRefs.add(name);
            try {
                Schema<?> resolved = components.getSchemas() != null ? (Schema<?>) components.getSchemas().get(name) : null;
                if (resolved != null) {
                    return buildExampleFromSchema(resolved, components, visitedRefs);
                }
            } finally {
                visitedRefs.remove(name);
            }
            return new LinkedHashMap<String, Object>();
        }
        Map<String, Schema> props = schema.getProperties();
        if (props != null && !props.isEmpty()) {
            Map<String, Object> obj = new LinkedHashMap<>();
            for (Map.Entry<String, Schema> e : props.entrySet()) {
                Schema propSchema = e.getValue();
                Object val = buildExampleFromSchema((Schema<?>) propSchema, components, visitedRefs);
                if (val != null) {
                    obj.put(e.getKey(), val);
                } else {
                    obj.put(e.getKey(), defaultForType((Schema<?>) propSchema));
                }
            }
            return obj;
        }
        return defaultForType(schema);
    }

    private Object defaultForType(Schema<?> schema) {
        if (schema == null) {
            return null;
        }
        String type = schema.getType();
        if (type == null) {
            return schema.getExample() != null ? schema.getExample() : "string";
        }
        switch (type) {
            case "string":
                return schema.getExample() != null ? schema.getExample() : "string";
            case "integer":
            case "number":
                return schema.getExample() != null ? schema.getExample() : 0;
            case "boolean":
                return schema.getExample() != null ? schema.getExample() : true;
            case "array":
                return new Object[0];
            case "object":
                return new LinkedHashMap<String, Object>();
            default:
                return "string";
        }
    }
}
