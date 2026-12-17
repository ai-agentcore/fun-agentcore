package com.funagent.support.enums;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;

/** Agent types that own a runtime and can consume FunAgent advanced setting options. */
public enum AgentAdvancedSettingType {
    MANAGED_AGENT("ManagedAgent", false),
    CUSTOM_AGENT("CustomAgent", true);

    private final String value;
    private final boolean loggingSupported;

    AgentAdvancedSettingType(String value, boolean loggingSupported) {
        this.value = value;
        this.loggingSupported = loggingSupported;
    }

    public String value() {
        return value;
    }

    public boolean loggingSupported() {
        return loggingSupported;
    }

    public static AgentAdvancedSettingType parse(String value) {
        if (value != null) {
            String normalized = value.trim().replace("-", "").replace("_", "");
            for (AgentAdvancedSettingType type : values()) {
                if (type.value.replace("_", "").equalsIgnoreCase(normalized)) {
                    return type;
                }
            }
        }
        throw new BusinessException(
                ErrorCode.INVALID_PARAMETER,
                "agentType 无效，可选值：ManagedAgent,CustomAgent；ExternalAgent 不支持运行环境预配置");
    }
}
