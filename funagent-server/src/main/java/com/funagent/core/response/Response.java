package com.funagent.core.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

/**
 * 统一 API 响应格式。
 * 成功示例：{"code":"200","data":{...},"httpStatusCode":"200","requestId":"xxx","successResponse":true}
 * 失败示例：{"code":"INVALID_PARAMETER","message":"...","data":null,"httpStatusCode":"400","requestId":"xxx","successResponse":false}
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Response<T> {

    private String code;
    private String message;
    private T data;
    private String httpStatusCode;
    private String requestId;
    private Boolean successResponse;

    /** 成功：code 200，业务数据放在 data */
    public static <T> Response<T> ok(T data) {
        String requestId = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        return new Response<T>()
                .setCode("200")
                .setData(data)
                .setHttpStatusCode("200")
                .setRequestId(requestId)
                .setSuccessResponse(true);
    }

    /** 成功：无 body 时 data 为 null */
    public static <T> Response<T> ok() {
        return ok(null);
    }

    /** 失败：code 为错误码，message 为错误信息 */
    public static <T> Response<T> fail(String code, String message) {
        return fail(code, message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /** 失败：指定 HTTP 状态码 */
    public static <T> Response<T> fail(String code, String message, HttpStatus httpStatus) {
        String requestId = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        return new Response<T>()
                .setCode(code)
                .setMessage(message)
                .setData(null)
                .setHttpStatusCode(String.valueOf(httpStatus.value()))
                .setRequestId(requestId)
                .setSuccessResponse(false);
    }

    /** 是否已为统一包装（用于 ResponseBodyAdvice 判断，避免重复包装） */
    public static boolean isWrapped(Object body) {
        return body instanceof Response;
    }
}
