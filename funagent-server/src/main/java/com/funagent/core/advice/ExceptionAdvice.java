package com.funagent.core.advice;

import com.aliyun.tea.TeaException;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.exception.OssFileUploadException;
import com.funagent.core.logging.AccessLogFilter;
import com.funagent.core.response.Response;
import java.io.IOException;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class ExceptionAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Response<Void>> handleUploadSize(MaxUploadSizeExceededException error,
            HttpServletRequest request) {
        Response<Void> resp = Response.fail(ErrorCode.INVALID_PARAMETER.name(), error.getMessage(),
                HttpStatus.PAYLOAD_TOO_LARGE);
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(resp);
    }

    @ExceptionHandler(OssFileUploadException.class)
    public ResponseEntity<Response<Void>> handleOssFileUpload(
            OssFileUploadException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode());
        Response<Void> resp = Response.fail(e.getCode(), e.getMessage(), status);
        applyRequestIdAndAccessLog(request, resp);
        if (e.getRequestId() != null) resp.setRequestId(e.getRequestId());
        return ResponseEntity.status(status).body(resp);
    }

    @ExceptionHandler(TeaException.class)
    public ResponseEntity<Response<Void>> handleOpenApiException(TeaException e, HttpServletRequest request) {
        // SDK failures before an HTTP response have no upstream status or response data.
        HttpStatus status = e.getStatusCode() == null
                ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.valueOf(e.getStatusCode());
        Response<Void> resp = Response.fail(e.getCode(), e.getMessage(), status);
        applyRequestIdAndAccessLog(request, resp);
        Object upstreamRequestId = e.getData() == null ? null : e.getData().get("RequestId");
        if (upstreamRequestId != null) {
            resp.setRequestId(String.valueOf(upstreamRequestId));
        }
        return ResponseEntity.status(status).body(resp);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Response<Void>> handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("[Business Exception] code: {}, message: {}", e.getCode(), e.getMessage());
        Response<Void> resp = Response.fail(e.getCode(), e.getMessage(), e.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(e.getStatus()).body(resp);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Response<Void>> handleParamVerifyException(
            BindException e, HttpServletRequest request) {
        String message =
                e.getBindingResult().getFieldErrors().stream()
                        .map(
                                fieldError ->
                                        fieldError.getField()
                                                + ": "
                                                + fieldError.getDefaultMessage())
                        .collect(Collectors.joining("; "));
        log.warn("[Validation Exception] invalid parameters: {}", message);
        Response<Void> resp = Response.fail(
                ErrorCode.INVALID_PARAMETER.name(),
                message,
                ErrorCode.INVALID_PARAMETER.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getStatus()).body(resp);
    }

    /** 请求体缺失、格式错误或无法解析时返回 400，避免 500。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Response<Void>> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpServletRequest request) {
        String message = e.getMessage() != null && e.getMessage().contains("Required request body is missing")
                ? "请求体不能为空"
                : "请求体格式错误或无法解析";
        log.warn("[Bad Request] invalid or missing body: {}", e.getMessage());
        Response<Void> resp = Response.fail(
                ErrorCode.INVALID_PARAMETER.name(),
                message,
                ErrorCode.INVALID_PARAMETER.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getStatus()).body(resp);
    }

    /** 必填请求参数缺失时返回 400。 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Response<Void>> handleMissingServletRequestParameter(
            MissingServletRequestParameterException e, HttpServletRequest request) {
        String message = "缺少必填参数: " + e.getParameterName();
        log.warn("[Bad Request] {}", message);
        Response<Void> resp = Response.fail(
                ErrorCode.INVALID_PARAMETER.name(),
                message,
                ErrorCode.INVALID_PARAMETER.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getStatus()).body(resp);
    }

    /** @Validated 方法参数校验失败（如 @RequestParam @NotBlank）时返回 400。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Response<Void>> handleConstraintViolation(
            ConstraintViolationException e, HttpServletRequest request) {
        String message = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        log.warn("[Validation Exception] constraint violation: {}", message);
        Response<Void> resp = Response.fail(
                ErrorCode.INVALID_PARAMETER.name(),
                message,
                ErrorCode.INVALID_PARAMETER.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getStatus()).body(resp);
    }

    /** 非法参数（如传入 null 导致 IllegalArgumentException）时返回 400，避免 500。 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Response<Void>> handleIllegalArgumentException(
            IllegalArgumentException e, HttpServletRequest request) {
        log.warn("[Bad Request] invalid argument: {}", e.getMessage());
        Response<Void> resp = Response.fail(
                ErrorCode.INVALID_PARAMETER.name(),
                e.getMessage() != null ? e.getMessage() : "参数不合法",
                ErrorCode.INVALID_PARAMETER.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getStatus()).body(resp);
    }

    /**
     * Client disconnected before the response was sent (e.g. user closed tab or cancelled request).
     * Do not try to write a response; return null so no further write is attempted.
     */
    @ExceptionHandler(ClientAbortException.class)
    public ResponseEntity<Response<Void>> handleClientAbort(ClientAbortException e) {
        log.debug("Client aborted request: {}", e.getMessage());
        return null;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleSystemException(Exception e, HttpServletRequest request) {
        if (isClientGone(e)) {
            log.debug("Client disconnected before error response could be sent: {}", e.getMessage());
            return null;
        }
        log.error(
                "[System Exception] type: {}, message: {}",
                e.getClass().getSimpleName(),
                e.getMessage(),
                e);
        Response<Void> resp = Response.fail(
                ErrorCode.INTERNAL_ERROR.name(),
                ErrorCode.INTERNAL_ERROR.getMessage(e.getMessage()),
                ErrorCode.INTERNAL_ERROR.getStatus());
        applyRequestIdAndAccessLog(request, resp);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getStatus()).body(resp);
    }

    private static void applyRequestIdAndAccessLog(HttpServletRequest request, Response<Void> resp) {
        if (request == null) {
            return;
        }
        String requestId = (String) request.getAttribute(AccessLogFilter.ATTR_REQUEST_ID);
        if (requestId != null) {
            resp.setRequestId(requestId);
        }
        request.setAttribute(AccessLogFilter.ATTR_CODE, resp.getCode());
        request.setAttribute(AccessLogFilter.ATTR_ERR_MESSAGE, resp.getMessage());
    }

    private static boolean isClientGone(Throwable t) {
        for (Throwable x = t; x != null; x = x.getCause()) {
            if (x instanceof ClientAbortException) {
                return true;
            }
            if (x instanceof IOException && "Broken pipe".equals(x.getMessage())) {
                return true;
            }
        }
        return false;
    }
}
