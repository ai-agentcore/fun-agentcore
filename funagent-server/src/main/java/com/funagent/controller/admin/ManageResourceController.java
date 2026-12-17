package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.agentcore.ListKnowledgeBaseConnectionsParam;
import com.funagent.dto.params.agentcore.agent.*;
import com.funagent.dto.params.agentcore.credential.ListCredentialsParam;
import com.funagent.dto.params.agentcore.endpoint.ListServiceEndpointsParam;
import com.funagent.dto.params.agentcore.mcp.ListMcpsParam;
import com.funagent.dto.params.agentcore.memory.ListMemoryStoresParam;
import com.funagent.dto.params.agentcore.model.ListModelConnectionsParam;
import com.funagent.dto.params.agentcore.model.ListModelsParam;
import com.funagent.dto.params.agentcore.skill.ListSkillsParam;
import com.funagent.dto.params.agentcore.workspace.ListWorkspacesParam;
import com.funagent.dto.result.agentcore.agent.*;
import com.funagent.dto.result.agentcore.credential.CredentialListItemResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointListItemResult;
import com.funagent.dto.result.agentcore.KnowledgeBaseConnectionResult;
import com.funagent.dto.result.agentcore.mcp.McpListItemResult;
import com.funagent.dto.result.agentcore.memory.MemoryStoreListItemResult;
import com.funagent.dto.result.agentcore.model.ModelConnectionListItemResult;
import com.funagent.dto.result.agentcore.model.ModelListItemResult;
import com.funagent.dto.result.agentcore.skill.SkillPageResult;
import com.funagent.dto.result.agentcore.workspace.WorkspaceListItemResult;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAgentAggregationService;
import com.funagent.service.AgentCoreApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理员-AgentCore 资源目录", description = "供 Workspace 与资源授权界面选择资源")
@RestController
@RequestMapping("/manage/resources")
@RequiredArgsConstructor
@AdminAuth
public class ManageResourceController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAgentAggregationService agentAggregationService;

    @Operation(
            operationId = "adminListWorkspaces",
            summary = "查询工作空间目录",
            description = "分页查询 AgentCore 工作空间，供管理员选择后继续配置工作空间级资源授权。")
    @GetMapping("/workspaces")
    public AgentCorePageResult<WorkspaceListItemResult> listWorkspaces(
            @Valid ListWorkspacesParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listWorkspaces(AgentCoreDtoMapper.toSdk(request)),
                WorkspaceListItemResult.class);
    }

    @Operation(
            operationId = "adminListAllAgents",
            summary = "全量查询 Agent 目录并分页",
            description =
                    "分别拉取指定工作空间下全部 ManagedAgent、CustomAgent 和 ExternalAgent，在 FunAgent 内存中过滤并按页返回。")
    @GetMapping("/workspaces/{workspaceId}/agents")
    public PageResult<AgentSummaryResult> listAllAgents(
            @PathVariable String workspaceId,
            @Parameter(description = "页码，从 1 开始")
                    @RequestParam(defaultValue = "1")
                    Integer pageNumber,
            @Parameter(description = "每页条数")
                    @RequestParam(defaultValue = "20")
                    Integer pageSize,
            @Parameter(description = "Agent 名称，可选，忽略大小写的子串匹配")
                    @RequestParam(required = false)
                    String name,
            @Parameter(description = "Agent 类型，可选：ManagedAgent、CustomAgent、ExternalAgent")
                    @RequestParam(required = false)
                    String agentType) {
        int normalizedPageNumber = pageNumber != null && pageNumber >= 1 ? pageNumber : 1;
        int normalizedPageSize = pageSize != null && pageSize > 0 ? pageSize : 20;
        List<AgentSummaryResult> all = agentAggregationService.listAll(workspaceId, agentType);
        List<AgentSummaryResult> filtered = filterAgentsByName(all, name);

        long from = ((long) normalizedPageNumber - 1) * normalizedPageSize;
        int fromIndex = from < filtered.size() ? (int) from : filtered.size();
        int toIndex = (int) Math.min(from + normalizedPageSize, filtered.size());
        List<AgentSummaryResult> pageItems = fromIndex < toIndex
                ? new ArrayList<>(filtered.subList(fromIndex, toIndex))
                : Collections.emptyList();
        return PageResult.of(
                pageItems, normalizedPageNumber, normalizedPageSize, filtered.size());
    }

    private static List<AgentSummaryResult> filterAgentsByName(
            List<AgentSummaryResult> agents, String name) {
        if (!StringUtils.hasText(name)) {
            return agents;
        }
        String needle = name.trim().toLowerCase(Locale.ROOT);
        return agents.stream()
                .filter(agent -> {
                    String value = agent.getName();
                    return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
                })
                .collect(Collectors.toList());
    }

    @Operation(
            operationId = "adminListManagedAgents",
            summary = "查询 ManagedAgent 目录",
            description = "分页查询指定工作空间下的 ManagedAgent，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/managed-agents")
    public AgentCorePageResult<ManagedAgentListItemResult> listManagedAgents(
            @PathVariable String workspaceId, @Valid ListManagedAgentsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listManagedAgents(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ManagedAgentListItemResult.class);
    }

    @Operation(
            operationId = "adminListCustomAgents",
            summary = "查询 CustomAgent 目录",
            description = "分页查询指定工作空间下的 CustomAgent，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/custom-agents")
    public AgentCorePageResult<CustomAgentListItemResult> listCustomAgents(
            @PathVariable String workspaceId, @Valid ListCustomAgentsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listCustomAgents(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                CustomAgentListItemResult.class);
    }

    @Operation(
            operationId = "adminListExternalAgents",
            summary = "查询 ExternalAgent 目录",
            description = "分页查询指定工作空间下的 ExternalAgent，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/external-agents")
    public AgentCorePageResult<ExternalAgentListItemResult> listExternalAgents(
            @PathVariable String workspaceId, @Valid ListExternalAgentsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listExternalAgents(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ExternalAgentListItemResult.class);
    }

    @Operation(
            operationId = "adminListServiceEndpoints",
            summary = "查询 ServiceEndpoint 目录",
            description = "分页查询指定工作空间下的 ServiceEndpoint，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/service-endpoints")
    public AgentCorePageResult<ServiceEndpointListItemResult> listServiceEndpoints(
            @PathVariable String workspaceId, @Valid ListServiceEndpointsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listServiceEndpoints(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ServiceEndpointListItemResult.class);
    }

    @Operation(
            operationId = "adminListModelConnections",
            summary = "查询模型连接目录",
            description = "分页查询指定工作空间下的 ModelConnection，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/model-connections")
    public AgentCorePageResult<ModelConnectionListItemResult> listModelConnections(
            @PathVariable String workspaceId, @Valid ListModelConnectionsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listModelConnections(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ModelConnectionListItemResult.class);
    }

    @Operation(
            operationId = "adminListModels",
            summary = "查询模型目录",
            description = "分页查询指定工作空间下的 Model，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/models")
    public AgentCorePageResult<ModelListItemResult> listModels(
            @PathVariable String workspaceId, @Valid ListModelsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listModels(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ModelListItemResult.class);
    }

    @Operation(
            operationId = "adminListCredentials",
            summary = "查询凭据目录",
            description = "分页查询指定工作空间下的 Credential，供管理员配置用户或用户组的资源授权；不返回凭据秘密值。")
    @GetMapping("/workspaces/{workspaceId}/credentials")
    public AgentCorePageResult<CredentialListItemResult> listCredentials(
            @PathVariable String workspaceId, @Valid ListCredentialsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listCredentials(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                CredentialListItemResult.class);
    }

    @Operation(
            operationId = "adminListMcpServers",
            summary = "查询 MCP Server 目录",
            description = "分页查询指定工作空间下的 MCP Server，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/mcp-servers")
    public AgentCorePageResult<McpListItemResult> listMcps(
            @PathVariable String workspaceId, @Valid ListMcpsParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMcps(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                McpListItemResult.class);
    }

    @Operation(
            operationId = "adminListKnowledgeBaseConnections",
            summary = "查询知识库连接目录",
            description =
                    "分页查询指定工作空间下的知识库连接。连接由 AgentCore MCP Server 承载，FunAgent 固定按 KNOWLEDGE_BASE 官方标签及启用状态筛选；授权时资源类型仍为 MCP_SERVER。")
    @GetMapping("/workspaces/{workspaceId}/knowledge-base-connections")
    public AgentCorePageResult<KnowledgeBaseConnectionResult> listKnowledgeBaseConnections(
            @PathVariable String workspaceId,
            @Valid ListKnowledgeBaseConnectionsParam request) {
        return AgentCoreDtoMapper.knowledgeBasePage(
                agentCoreApiService.listMcps(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)));
    }

    @Operation(
            operationId = "adminListSkills",
            summary = "查询 Skill 目录",
            description = "查询指定工作空间下的 Skill，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/skills")
    public SkillPageResult listSkills(
            @PathVariable String workspaceId, @Valid ListSkillsParam request) {
        return AgentCoreDtoMapper.result(
                agentCoreApiService.listSkills(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                SkillPageResult.class);
    }

    @Operation(
            operationId = "adminListMemoryStores",
            summary = "查询 MemoryStore 目录",
            description = "分页查询指定工作空间下的 MemoryStore，供管理员配置用户或用户组的资源授权。")
    @GetMapping("/workspaces/{workspaceId}/memorystores")
    public AgentCorePageResult<MemoryStoreListItemResult> listMemoryStores(
            @PathVariable String workspaceId, @Valid ListMemoryStoresParam request) {
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemoryStores(
                        workspaceId, AgentCoreDtoMapper.toSdk(request)),
                MemoryStoreListItemResult.class);
    }
}
