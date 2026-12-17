package com.funagent.core.exception;

import cn.hutool.core.util.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "{}"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "请求无效：{}"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "认证失败：{}"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "资源不存在：{}:{}"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "权限不足：{}"),
    CONFLICT(HttpStatus.CONFLICT, "资源冲突：{}"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误：{}"),
    ;

    private final HttpStatus status;
    private final String messagePattern;

    public String getMessage(Object... args) {
        try {
            return StrUtil.format(messagePattern, args);
        } catch (Exception e) {
            return messagePattern;
        }
    }
}
