package com.funagent.config;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.Map;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;

/**
 * 统一将 Controller 的 200 响应在 Swagger 中展示为 {@link com.funagent.core.response.Response} 结构：
 * code、data（原返回值）、httpStatusCode、requestId、successResponse。
 * 与 {@link com.funagent.core.advice.ResponseWrapAdvice} 行为一致，仅作用于 com.funagent.controller 包下接口。
 */
@Component
public class ResponseWrapOperationCustomizer implements OperationCustomizer {

    private static final String CONTROLLER_PACKAGE = "com.funagent.controller";

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        if (handlerMethod == null || !handlerMethod.getBeanType().getPackage().getName().startsWith(CONTROLLER_PACKAGE)) {
            return operation;
        }
        ApiResponses responses = operation.getResponses();
        if (responses == null) {
            return operation;
        }
        ApiResponse ok = responses.get("200");
        if (ok == null) {
            return operation;
        }
        Content content = ok.getContent();
        if (content == null || content.isEmpty()) {
            return operation;
        }
        for (Map.Entry<String, MediaType> entry : content.entrySet()) {
            Schema<?> inner = entry.getValue().getSchema();
            if (inner != null) {
                entry.getValue().setSchema(buildWrappedSchema(inner));
            }
        }
        return operation;
    }

    private Schema<?> buildWrappedSchema(Schema<?> dataSchema) {
        Schema<Object> wrapper = new Schema<>();
        wrapper.type("object");
        wrapper.name("Response");
        wrapper.description("统一 API 响应：code、data 为业务数据、httpStatusCode、requestId、successResponse");
        wrapper.addProperty("code", new Schema<String>().type("string").description("业务状态码").example("200"));
        // 保留 data 对组件 schema 的引用，避免在 Swagger 中显示为 string
        Schema<?> dataProperty = dataSchema.get$ref() != null
                ? new Schema<>().$ref(dataSchema.get$ref())
                : dataSchema;
        wrapper.addProperty("data", dataProperty);
        wrapper.addProperty("httpStatusCode", new Schema<String>().type("string").description("HTTP 状态码").example("200"));
        wrapper.addProperty("requestId", new Schema<String>().type("string").description("请求唯一标识"));
        Schema<Boolean> successSchema = new BooleanSchema();
        successSchema.setDescription("是否成功");
        successSchema.setDefault(true);
        wrapper.addProperty("successResponse", successSchema);
        return wrapper;
    }
}
