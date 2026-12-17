package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.agent.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.agent.*;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreAgentAggregationService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreExecutionRoleService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/** AgentCore native ManagedAgent, CustomAgent and ExternalAgent resource APIs. */
@Tag(name = "AgentCore Agent", description = "AgentCore 三类 Agent 原生资源 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreAgentController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAgentAggregationService agentAggregationService;
    private final AgentCoreAccessControlService accessControlService;
    private final AgentCoreExecutionRoleService executionRoleService;

    @Operation(operationId = "listAllAgents", summary = "聚合查询三类 Agent")
    @GetMapping("/agents")
    public AgentCorePageResult<AgentSummaryResult> listAllAgents(
            @PathVariable String workspaceId) {
        List<AgentSummaryResult> items = agentAggregationService.listAll(workspaceId, null);
        if (!accessControlService.hasCurrentUserAllResourceAccess(workspaceId)) {
            Set<String> managedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                    workspaceId, AgentCoreResourceType.MANAGED_AGENT);
            Set<String> customIds = accessControlService.getCurrentUserEffectiveResourceIds(
                    workspaceId, AgentCoreResourceType.CUSTOM_AGENT);
            Set<String> externalIds = accessControlService.getCurrentUserEffectiveResourceIds(
                    workspaceId, AgentCoreResourceType.EXTERNAL_AGENT);
            items = items.stream()
                    .filter(item -> isAllowedAgent(item, managedIds, customIds, externalIds))
                    .collect(Collectors.toList());
        }
        return AgentCorePageResult.of(items, null, null, items.size());
    }

    @Operation(operationId = "listManagedAgents", summary = "查询 ManagedAgent")
    @GetMapping("/managed-agents")
    public AgentCorePageResult<ManagedAgentListItemResult> listManagedAgents(
            @PathVariable String workspaceId, @Valid ListManagedAgentsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MANAGED_AGENT);
        AgentCorePageResult<ManagedAgentListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listManagedAgents(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ManagedAgentListItemResult.class);
        List<ManagedAgentListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getAgentId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createManagedAgent", summary = "创建 ManagedAgent")
    @PostMapping("/managed-agents")
    public CreateManagedAgentResult createManagedAgent(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateManagedAgentParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MANAGED_AGENT,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createManagedAgent(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateManagedAgentResult.class),
                CreateManagedAgentResult::getAgentId,
                CreateManagedAgentResult::getName);
    }

    @Operation(operationId = "getManagedAgent", summary = "查询 ManagedAgent 详情")
    @GetMapping("/managed-agents/{agentId}")
    public ManagedAgentResult getManagedAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MANAGED_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getManagedAgent(workspaceId, agentId), ManagedAgentResult.class);
    }

    @Operation(operationId = "updateManagedAgent", summary = "更新 ManagedAgent")
    @PatchMapping("/managed-agents/{agentId}")
    public UpdateManagedAgentResult updateManagedAgent(
            @PathVariable String workspaceId,
            @PathVariable String agentId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateManagedAgentParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MANAGED_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateManagedAgent(
                        workspaceId, agentId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateManagedAgentResult.class);
    }

    @Operation(operationId = "deleteManagedAgent", summary = "删除 ManagedAgent")
    @DeleteMapping("/managed-agents/{agentId}")
    public void deleteManagedAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MANAGED_AGENT, agentId);
        agentCoreApiService.deleteManagedAgent(workspaceId, agentId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.MANAGED_AGENT, agentId);
    }

    @Operation(operationId = "listCustomAgents", summary = "查询 CustomAgent")
    @GetMapping("/custom-agents")
    public AgentCorePageResult<CustomAgentListItemResult> listCustomAgents(
            @PathVariable String workspaceId, @Valid ListCustomAgentsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.CUSTOM_AGENT);
        AgentCorePageResult<CustomAgentListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listCustomAgents(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                CustomAgentListItemResult.class);
        List<CustomAgentListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getAgentId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createCustomAgent", summary = "创建 CustomAgent")
    @PostMapping("/custom-agents")
    public CreateCustomAgentResult createCustomAgent(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateCustomAgentParam body) {
        if (!StringUtils.hasText(body.getRoleArn())) {
            body.setRoleArn(executionRoleService.resolveDefaultCustomAgentRoleArn());
        }
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.CUSTOM_AGENT,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createCustomAgent(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateCustomAgentResult.class),
                CreateCustomAgentResult::getAgentId,
                CreateCustomAgentResult::getName);
    }

    @Operation(operationId = "getCustomAgent", summary = "查询 CustomAgent 详情")
    @GetMapping("/custom-agents/{agentId}")
    public CustomAgentResult getCustomAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CUSTOM_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getCustomAgent(workspaceId, agentId), CustomAgentResult.class);
    }

    @Operation(operationId = "updateCustomAgent", summary = "更新 CustomAgent")
    @PatchMapping("/custom-agents/{agentId}")
    public UpdateCustomAgentResult updateCustomAgent(
            @PathVariable String workspaceId,
            @PathVariable String agentId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateCustomAgentParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CUSTOM_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateCustomAgent(
                        workspaceId, agentId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateCustomAgentResult.class);
    }

    @Operation(operationId = "deleteCustomAgent", summary = "删除 CustomAgent")
    @DeleteMapping("/custom-agents/{agentId}")
    public void deleteCustomAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CUSTOM_AGENT, agentId);
        agentCoreApiService.deleteCustomAgent(workspaceId, agentId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.CUSTOM_AGENT, agentId);
    }

    @Operation(operationId = "listExternalAgents", summary = "查询 ExternalAgent")
    @GetMapping("/external-agents")
    public AgentCorePageResult<ExternalAgentListItemResult> listExternalAgents(
            @PathVariable String workspaceId, @Valid ListExternalAgentsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT);
        AgentCorePageResult<ExternalAgentListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listExternalAgents(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ExternalAgentListItemResult.class);
        List<ExternalAgentListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getAgentId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createExternalAgent", summary = "创建 ExternalAgent")
    @PostMapping("/external-agents")
    public CreateExternalAgentResult createExternalAgent(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateExternalAgentParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.EXTERNAL_AGENT,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createExternalAgent(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateExternalAgentResult.class),
                CreateExternalAgentResult::getAgentId,
                CreateExternalAgentResult::getName);
    }

    @Operation(operationId = "getExternalAgent", summary = "查询 ExternalAgent 详情")
    @GetMapping("/external-agents/{agentId}")
    public ExternalAgentResult getExternalAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getExternalAgent(workspaceId, agentId), ExternalAgentResult.class);
    }

    @Operation(operationId = "updateExternalAgent", summary = "更新 ExternalAgent")
    @PatchMapping("/external-agents/{agentId}")
    public UpdateExternalAgentResult updateExternalAgent(
            @PathVariable String workspaceId,
            @PathVariable String agentId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateExternalAgentParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateExternalAgent(
                        workspaceId, agentId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateExternalAgentResult.class);
    }

    @Operation(operationId = "deleteExternalAgent", summary = "删除 ExternalAgent")
    @DeleteMapping("/external-agents/{agentId}")
    public void deleteExternalAgent(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
        agentCoreApiService.deleteExternalAgent(workspaceId, agentId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
    }

    @Operation(operationId = "getExternalAgentBootstrapOptions", summary = "查询 ExternalAgent Bootstrap 网络选项")
    @GetMapping("/external-agents/{agentId}/bootstrap/options")
    public ExternalAgentBootstrapOptionsResult getExternalAgentBootstrapOptions(
            @PathVariable String workspaceId, @PathVariable String agentId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getExternalAgentBootstrapOptions(workspaceId, agentId),
                ExternalAgentBootstrapOptionsResult.class);
    }

    @Operation(operationId = "createExternalAgentBootstrapToken", summary = "创建 ExternalAgent 一次性 Bootstrap Token")
    @PostMapping("/external-agents/{agentId}/bootstrap/create")
    public CreateExternalAgentBootstrapTokenResult createExternalAgentBootstrapToken(
            @PathVariable String workspaceId,
            @PathVariable String agentId,
            @RequestBody @Valid CreateExternalAgentBootstrapTokenParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.EXTERNAL_AGENT, agentId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.createExternalAgentBootstrapToken(
                        workspaceId, agentId, AgentCoreDtoMapper.toSdk(body)),
                CreateExternalAgentBootstrapTokenResult.class);
    }

    private static boolean isAllowedAgent(
            AgentSummaryResult item,
            Set<String> managedIds,
            Set<String> customIds,
            Set<String> externalIds) {
        if (item.getAgentId() == null || item.getType() == null) {
            return false;
        }
        switch (item.getType()) {
            case "ManagedAgent":
                return managedIds.contains(item.getAgentId());
            case "CustomAgent":
                return customIds.contains(item.getAgentId());
            case "ExternalAgent":
                return externalIds.contains(item.getAgentId());
            default:
                return false;
        }
    }
}
