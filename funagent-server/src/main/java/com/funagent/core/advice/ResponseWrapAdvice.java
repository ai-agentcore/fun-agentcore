package com.funagent.core.advice;

import com.funagent.core.logging.AccessLogFilter;
import com.funagent.core.response.Response;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.core.ResolvableType;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * 将 Controller 返回值统一包装为 {@link Response} 格式（code、data、httpStatusCode、requestId、successResponse）。
 * 若返回值已是 Response（如异常处理器返回），则不再包装。
 * 统一使用 AccessLogFilter 设置的 requestId，并写入 code、errMessage、traceId 供 access.log 使用。
 */
@RestControllerAdvice(basePackages = "com.funagent.controller")
public class ResponseWrapAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        // ResponseEntity<T>：用 ResolvableType 解析 T。getNestedParameterType() 对 ResponseEntity<byte[]>
        // 常为 Object，会导致仍走包装逻辑，ByteArrayHttpMessageConverter 写入时 ClassCastException。
        Class<?> entityBodyType = resolveResponseEntityBodyType(returnType);
        if (entityBodyType != null) {
            if (Resource.class.isAssignableFrom(entityBodyType)) {
                return false;
            }
            if (StreamingResponseBody.class.isAssignableFrom(entityBodyType)) {
                return false;
            }
            if (entityBodyType.isArray() && entityBodyType.getComponentType() == byte.class) {
                return false;
            }
        }
        return true;
    }

    /** {@link ResponseEntity} 的泛型 T；非 ResponseEntity 返回 null。 */
    private static Class<?> resolveResponseEntityBodyType(MethodParameter returnType) {
        if (!ResponseEntity.class.isAssignableFrom(returnType.getParameterType())) {
            return null;
        }
        ResolvableType rt = ResolvableType.forMethodParameter(returnType);
        return rt.getGeneric(0).resolve();
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body instanceof Resource) {
            return body;
        }
        if (body instanceof byte[]) {
            return body;
        }
        HttpServletRequest servletRequest = getServletRequest(request);
        String requestId = getOrCreateRequestId(servletRequest);

        if (Response.isWrapped(body)) {
            Response<?> resp = (Response<?>) body;
            resp.setRequestId(requestId);
            setAccessLogAttributes(servletRequest, resp.getCode(), resp.getMessage(), resp.getData());
            return body;
        }
        Response<Object> resp = Response.ok(body);
        resp.setRequestId(requestId);
        setAccessLogAttributes(servletRequest, resp.getCode(), null, body);
        return resp;
    }

    private static HttpServletRequest getServletRequest(ServerHttpRequest request) {
        return request instanceof ServletServerHttpRequest
                ? ((ServletServerHttpRequest) request).getServletRequest()
                : null;
    }

    private static String getOrCreateRequestId(HttpServletRequest req) {
        if (req == null) {
            return UUID.randomUUID().toString().replace("-", "").toUpperCase();
        }
        String requestId = (String) req.getAttribute(AccessLogFilter.ATTR_REQUEST_ID);
        if (requestId == null) {
            requestId = UUID.randomUUID().toString().replace("-", "").toUpperCase();
            req.setAttribute(AccessLogFilter.ATTR_REQUEST_ID, requestId);
        }
        return requestId;
    }

    private static void setAccessLogAttributes(HttpServletRequest req, String code, String errMessage, Object data) {
        if (req == null) {
            return;
        }
        req.setAttribute(AccessLogFilter.ATTR_CODE, code);
        req.setAttribute(AccessLogFilter.ATTR_ERR_MESSAGE, errMessage);
        req.setAttribute(AccessLogFilter.ATTR_TRACE_ID, getTraceIdFromData(data));
    }

    private static String getTraceIdFromData(Object data) {
        if (data == null) {
            return null;
        }
        try {
            java.lang.reflect.Method m = data.getClass().getMethod("getRequestId");
            if (m != null && m.getReturnType() == String.class) {
                return (String) m.invoke(data);
            }
        } catch (Exception ignored) {
            // no getRequestId
        }
        return null;
    }
}
