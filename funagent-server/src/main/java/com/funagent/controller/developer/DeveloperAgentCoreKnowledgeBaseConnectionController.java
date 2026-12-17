package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.ListKnowledgeBaseConnectionsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.KnowledgeBaseConnectionResult;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "知识库连接", description = "查询当前工作空间中可用的知识库连接")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/knowledge-base-connections")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreKnowledgeBaseConnectionController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(
            operationId = "listKnowledgeBaseConnections",
            summary = "查询知识库连接",
            description =
                    "分页查询当前用户在指定工作空间下有权访问的知识库连接。连接由 AgentCore MCP Server 承载，FunAgent 固定按 KNOWLEDGE_BASE 官方标签及启用状态筛选。")
    @GetMapping
    public AgentCorePageResult<KnowledgeBaseConnectionResult> listKnowledgeBaseConnections(
            @PathVariable String workspaceId,
            @Valid ListKnowledgeBaseConnectionsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MCP_SERVER);
        AgentCorePageResult<KnowledgeBaseConnectionResult> page =
                AgentCoreDtoMapper.knowledgeBasePage(
                        agentCoreApiService.listMcps(
                                workspaceId, AgentCoreDtoMapper.toSdk(request)));
        List<KnowledgeBaseConnectionResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getMcpServerId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items,
                page.getMaxResults(),
                page.getNextToken(),
                allAccess ? page.getTotalCount() : null);
    }
}
