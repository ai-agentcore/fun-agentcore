package com.funagent.config;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** AgentCore OpenAPI client settings. Credentials continue to come from key_credential. */
@Data
@Component
@ConfigurationProperties(prefix = "aliyun.agentcore")
public class AgentCoreProperties {

    /** Optional endpoint override, for example agentcore-pre.aliyuncs.com. */
    private String endpoint;

    /** Optional deployment override for the official Memory MCP template. */
    private String memoryMcpMarketItemId;

    /** Official Memory MCP templates by region; defaults are shipped in application.yml. */
    private Map<String, String> memoryMcpMarketItemIds = new LinkedHashMap<>();

    /**
     * Execution role used when FunAgent starts the official Memory MCP. It is a deployment
     * setting and is never accepted from ordinary users.
     */
    private String memoryMcpExecutionRoleArn;
}
