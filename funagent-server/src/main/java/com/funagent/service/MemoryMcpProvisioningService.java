package com.funagent.service;

import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.mcpmarket.McpMarketItemResult;

/** Starts the official Memory MCP without exposing template or RAM details to end users. */
public interface MemoryMcpProvisioningService {

    McpMarketItemResult getTemplate(String workspaceId);

    InstallMcpMarketItemResult start(
            String workspaceId, String memoryStoreName, String clientToken);
}
