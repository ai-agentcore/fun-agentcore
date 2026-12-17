package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.mcp.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.mcp.*;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** AgentCore MCP Server and MCP Tool APIs. */
@Tag(name = "AgentCore MCP", description = "AgentCore MCP Server 与 Tool 资源 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/mcp-servers")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreMcpController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(operationId = "listMcpServers", summary = "查询 MCP Server")
    @GetMapping
    public AgentCorePageResult<McpListItemResult> listMcps(
            @PathVariable String workspaceId, @Valid ListMcpsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MCP_SERVER);
        AgentCorePageResult<McpListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listMcps(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                McpListItemResult.class);
        List<McpListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getMcpServerId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createMcpServer", summary = "创建 MCP Server")
    @PostMapping
    public CreateMcpResult createMcp(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateMcpParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MCP_SERVER,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createMcp(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateMcpResult.class),
                CreateMcpResult::getMcpServerId,
                CreateMcpResult::getName);
    }

    @Operation(operationId = "getMcpServer", summary = "查询 MCP Server 详情")
    @GetMapping("/{mcpServerId}")
    public McpResult getMcp(
            @PathVariable String workspaceId, @PathVariable String mcpServerId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MCP_SERVER, mcpServerId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMcp(workspaceId, mcpServerId), McpResult.class);
    }

    @Operation(operationId = "updateMcpServer", summary = "更新 MCP Server")
    @PutMapping("/{mcpServerId}")
    public void updateMcp(
            @PathVariable String workspaceId,
            @PathVariable String mcpServerId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateMcpParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MCP_SERVER, mcpServerId);
        agentCoreApiService.updateMcp(
                workspaceId, mcpServerId, AgentCoreDtoMapper.toSdk(body, clientToken));
    }

    @Operation(operationId = "deleteMcpServer", summary = "删除 MCP Server")
    @DeleteMapping("/{mcpServerId}")
    public void deleteMcp(
            @PathVariable String workspaceId, @PathVariable String mcpServerId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MCP_SERVER, mcpServerId);
        agentCoreApiService.deleteMcp(workspaceId, mcpServerId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.MCP_SERVER, mcpServerId);
    }

    @Operation(operationId = "listMcpTools", summary = "查询 MCP Tool")
    @GetMapping("/{mcpServerId}/tools")
    public AgentCorePageResult<McpToolListItemResult> listMcpTools(
            @PathVariable String workspaceId,
            @PathVariable String mcpServerId,
            @Valid ListMcpToolsParam request) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MCP_SERVER, mcpServerId);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMcpTools(
                        workspaceId, mcpServerId, AgentCoreDtoMapper.toSdk(request)),
                McpToolListItemResult.class);
    }
}
