package com.funagent.service;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;

/** Converts checked Tea model-construction failures into FunAgent validation errors. */
public final class AgentCoreRequestBodyBuilder {

    private AgentCoreRequestBodyBuilder() {}

    public static <T> T build(CheckedBuilder<T> builder) {
        try {
            return builder.build();
        } catch (Exception e) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, e, "invalid AgentCore request body");
        }
    }

    @FunctionalInterface
    public interface CheckedBuilder<T> {
        T build() throws Exception;
    }
}
