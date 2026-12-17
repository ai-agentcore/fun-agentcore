package com.funagent.support.enums;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Stable FunAgent resource type names aligned with AgentCore resource families. */
public enum AgentCoreResourceType {
    MANAGED_AGENT("ManagedAgent"),
    CUSTOM_AGENT("CustomAgent"),
    EXTERNAL_AGENT("ExternalAgent"),
    MODEL_CONNECTION("ModelConnection"),
    MODEL("Model"),
    CREDENTIAL("Credential"),
    MCP_SERVER("Mcp"),
    KNOWLEDGE_BASE("KnowledgeBase"),
    MEMORY_STORE("MemoryStore"),
    SERVICE_ENDPOINT("ServiceEndpoint"),
    SKILL("Skill");

    private final String value;

    AgentCoreResourceType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public String displayName() {
        return this == KNOWLEDGE_BASE ? "知识库" : value;
    }

    public static AgentCoreResourceType parse(String value) {
        if (value != null) {
            String normalized = value.trim().replace("-", "").replace("_", "");
            for (AgentCoreResourceType type : values()) {
                if (type.value.replace("_", "").equalsIgnoreCase(normalized)) {
                    return type;
                }
            }
        }
        throw new BusinessException(
                ErrorCode.INVALID_PARAMETER,
                "resourceType 无效，可选值：" + String.join(",", supportedValues()));
    }

    public static List<String> supportedValues() {
        return Arrays.stream(values()).map(AgentCoreResourceType::value).collect(Collectors.toList());
    }
}
