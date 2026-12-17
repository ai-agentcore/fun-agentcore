package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.dto.params.agentcore.mcpmarket.ListMcpMarketItemsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.mcpmarket.McpMarketItemResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.MemoryMcpProvisioningService;
import com.funagent.service.McpMarketProvisioningService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** AgentCore MCP market APIs used by resource-specific integrations such as MemoryStore. */
@Tag(name = "AgentCore MCP Market", description = "AgentCore MCP 市场模板与安装 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/mcp-market")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreMcpMarketController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;
    private final MemoryMcpProvisioningService memoryMcpProvisioningService;
    private final McpMarketProvisioningService mcpMarketProvisioningService;

    @Operation(operationId = "listMcpMarketItems", summary = "查询 MCP 市场模板")
    @GetMapping("/items")
    public AgentCorePageResult<McpMarketItemResult> listMcpMarketItems(
            @PathVariable String workspaceId, @Valid ListMcpMarketItemsParam request) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMcpMarketItems(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                McpMarketItemResult.class);
    }

    @Operation(operationId = "getMcpMarketItem", summary = "查询 MCP 市场模板详情与配置表单")
    @GetMapping("/items/{marketItemId}")
    public McpMarketItemResult getMcpMarketItem(
            @PathVariable String workspaceId, @PathVariable String marketItemId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMcpMarketItem(workspaceId, marketItemId), McpMarketItemResult.class);
    }

    @Operation(operationId = "getConfiguredMemoryMcpTemplate", summary = "查询当前部署配置的记忆 MCP 模板")
    @GetMapping("/memory-template")
    public McpMarketItemResult getConfiguredMemoryMcpTemplate(
            @PathVariable String workspaceId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return memoryMcpProvisioningService.getTemplate(workspaceId);
    }

    @Operation(operationId = "installMcpMarketItem", summary = "安装 MCP 市场模板")
    @PostMapping("/items/{marketItemId}/install")
    public InstallMcpMarketItemResult installMcpMarketItem(
            @PathVariable String workspaceId,
            @PathVariable String marketItemId,
            @RequestParam String templateVersion,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid InstallMcpMarketItemParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MCP_SERVER,
                () -> mcpMarketProvisioningService.install(
                        workspaceId, marketItemId, templateVersion, clientToken, body),
                InstallMcpMarketItemResult::getMcpServerId,
                InstallMcpMarketItemResult::getName);
    }
}
