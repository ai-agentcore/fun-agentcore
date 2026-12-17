package com.funagent.support.enums;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;

public enum WorkspaceAccessMode {
    ALL,
    SELECTED;

    public static WorkspaceAccessMode parse(String value) {
        if (value != null) {
            for (WorkspaceAccessMode mode : values()) {
                if (mode.name().equalsIgnoreCase(value.trim())) {
                    return mode;
                }
            }
        }
        throw new BusinessException(
                ErrorCode.INVALID_PARAMETER, "accessMode 无效，可选值：ALL,SELECTED");
    }
}
