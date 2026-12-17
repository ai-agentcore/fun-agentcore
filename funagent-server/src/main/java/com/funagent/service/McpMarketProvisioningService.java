package com.funagent.service;

import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;

public interface McpMarketProvisioningService {

    InstallMcpMarketItemResult install(String workspaceId, String marketItemId,
            String templateVersion, String clientToken, InstallMcpMarketItemParam body);
}
