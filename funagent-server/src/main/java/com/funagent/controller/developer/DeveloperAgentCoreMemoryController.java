package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.memory.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.memory.*;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.MemoryMcpProvisioningService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Workspace-scoped memory stores, memories, source sessions, rules and extraction tasks. */
@Tag(name = "AgentCore Memory", description = "记忆空间、记忆项、来源会话、提取规则与任务 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/memorystores")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreMemoryController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;
    private final MemoryMcpProvisioningService memoryMcpProvisioningService;

    @Operation(operationId = "listMemoryStores", summary = "查询 MemoryStore")
    @GetMapping
    public AgentCorePageResult<MemoryStoreListItemResult> listMemoryStores(
            @PathVariable String workspaceId, @Valid ListMemoryStoresParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MEMORY_STORE);
        AgentCorePageResult<MemoryStoreListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listMemoryStores(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                MemoryStoreListItemResult.class);
        List<MemoryStoreListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getMemoryStoreName()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createMemoryStore", summary = "创建 MemoryStore")
    @PostMapping
    public CreateMemoryStoreResult createMemoryStore(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateMemoryStoreParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MEMORY_STORE,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createMemoryStore(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateMemoryStoreResult.class),
                CreateMemoryStoreResult::getMemoryStoreId,
                CreateMemoryStoreResult::getMemoryStoreName);
    }

    @Operation(operationId = "getMemoryStore", summary = "查询 MemoryStore 详情")
    @GetMapping("/{memoryStoreName}")
    public MemoryStoreResult getMemoryStore(
            @PathVariable String workspaceId, @PathVariable String memoryStoreName) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMemoryStore(workspaceId, memoryStoreName),
                MemoryStoreResult.class);
    }

    @Operation(operationId = "updateMemoryStore", summary = "更新 MemoryStore")
    @PutMapping("/{memoryStoreName}")
    public UpdateMemoryStoreResult updateMemoryStore(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateMemoryStoreParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateMemoryStore(
                        workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateMemoryStoreResult.class);
    }

    @Operation(operationId = "startMemoryMcp", summary = "为 MemoryStore 启动官方 MCP 服务")
    @PostMapping("/{memoryStoreName}/mcp")
    public InstallMcpMarketItemResult startMemoryMcp(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @RequestParam(required = false) String clientToken) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        MemoryStoreResult memoryStore = AgentCoreDtoMapper.result(
                agentCoreApiService.getMemoryStore(workspaceId, memoryStoreName),
                MemoryStoreResult.class);
        if (memoryStore == null || !"READY".equalsIgnoreCase(memoryStore.getStatus())) {
            throw new IllegalStateException("记忆空间尚未就绪，暂时不能启动 MCP 服务");
        }
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MCP_SERVER,
                () -> memoryMcpProvisioningService.start(
                        workspaceId, memoryStoreName, clientToken),
                InstallMcpMarketItemResult::getMcpServerId,
                InstallMcpMarketItemResult::getName);
    }

    @Operation(operationId = "deleteMemoryStore", summary = "删除 MemoryStore")
    @DeleteMapping("/{memoryStoreName}")
    public DeleteMemoryStoreResult deleteMemoryStore(
            @PathVariable String workspaceId, @PathVariable String memoryStoreName) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        DeleteMemoryStoreResult result = AgentCoreDtoMapper.result(
                agentCoreApiService.deleteMemoryStore(workspaceId, memoryStoreName),
                DeleteMemoryStoreResult.class);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.MEMORY_STORE, memoryStoreName);
        return result;
    }

    @Operation(operationId = "addMemories", summary = "添加 Memory")
    @PostMapping("/{memoryStoreName}/memories")
    public AddMemoriesResult addMemories(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @RequestBody @Valid AddMemoriesParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.addMemories(
                        workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(body)),
                AddMemoriesResult.class);
    }

    @Operation(operationId = "listMemories", summary = "查询 Memory 列表")
    @GetMapping("/{memoryStoreName}/memories")
    public AgentCorePageResult<MemoryListItemResult> listMemories(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @Valid ListMemoriesParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemories(
                        workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(request)),
                MemoryListItemResult.class);
    }

    @Operation(operationId = "searchMemories", summary = "搜索 Memory")
    @PostMapping("/{memoryStoreName}/memories/search")
    public SearchMemoriesResult searchMemories(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @RequestBody @Valid SearchMemoriesParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.searchMemories(
                        workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(body)),
                SearchMemoriesResult.class);
    }

    @Operation(operationId = "getMemory", summary = "查询 Memory 详情")
    @GetMapping("/{memoryStoreName}/memories/{memoryId}")
    public MemoryResult getMemory(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String memoryId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMemory(workspaceId, memoryStoreName, memoryId),
                MemoryResult.class);
    }

    @Operation(operationId = "updateMemory", summary = "更新 Memory")
    @PutMapping("/{memoryStoreName}/memories/{memoryId}")
    public UpdateMemoryResult updateMemory(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String memoryId,
            @RequestBody @Valid UpdateMemoryParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateMemory(
                        workspaceId, memoryStoreName, memoryId, AgentCoreDtoMapper.toSdk(body)),
                UpdateMemoryResult.class);
    }

    @Operation(operationId = "deleteMemory", summary = "删除 Memory")
    @DeleteMapping("/{memoryStoreName}/memories/{memoryId}")
    public void deleteMemory(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String memoryId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        agentCoreApiService.deleteMemory(workspaceId, memoryStoreName, memoryId);
    }

    @Operation(operationId = "getMemoryTask", summary = "查询 Memory 任务")
    @GetMapping("/{memoryStoreName}/memory-tasks/{taskId}")
    public MemoryTaskResult getMemoryTask(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String taskId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMemoryTask(workspaceId, memoryStoreName, taskId),
                MemoryTaskResult.class);
    }

    @Operation(operationId = "listMemorySessions", summary = "查询记忆来源会话")
    @GetMapping("/{memoryStoreName}/sessions")
    public AgentCorePageResult<MemorySessionListItemResult> listMemorySessions(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @Valid ListMemorySessionsParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemorySessions(workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(request)),
                MemorySessionListItemResult.class);
    }

    @Operation(operationId = "listMemorySessionMessages", summary = "查询记忆来源会话消息")
    @GetMapping("/{memoryStoreName}/messages")
    public AgentCorePageResult<MemorySessionMessageListItemResult> listMemorySessionMessages(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @Valid ListMemorySessionMessagesParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemorySessionMessages(workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(request)),
                MemorySessionMessageListItemResult.class);
    }

    @Operation(operationId = "deleteMemorySession", summary = "删除记忆来源会话及其事件历史")
    @DeleteMapping("/{memoryStoreName}/memory-sessions/{sessionId}")
    public void deleteMemorySession(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String sessionId,
            @Valid DeleteMemorySessionParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        agentCoreApiService.deleteMemorySession(workspaceId, memoryStoreName, sessionId, AgentCoreDtoMapper.toSdk(request));
    }

    @Operation(operationId = "createMemoryRule", summary = "创建记忆提取规则")
    @PostMapping("/{memoryStoreName}/memory-rules")
    public CreateMemoryRuleResult createMemoryRule(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @RequestBody @Valid CreateMemoryRuleParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.createMemoryRule(workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(body)),
                CreateMemoryRuleResult.class);
    }

    @Operation(operationId = "listMemoryRules", summary = "查询记忆提取规则")
    @GetMapping("/{memoryStoreName}/memory-rules")
    public AgentCorePageResult<MemoryRuleListItemResult> listMemoryRules(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @Valid ListMemoryRulesParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemoryRules(workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(request)),
                MemoryRuleListItemResult.class);
    }

    @Operation(operationId = "getMemoryRule", summary = "查询记忆提取规则详情和执行统计")
    @GetMapping("/{memoryStoreName}/memory-rules/{ruleId}")
    public MemoryRuleResult getMemoryRule(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String ruleId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getMemoryRule(workspaceId, memoryStoreName, ruleId), MemoryRuleResult.class);
    }

    @Operation(operationId = "updateMemoryRule", summary = "更新记忆提取规则")
    @PutMapping("/{memoryStoreName}/memory-rules/{ruleId}")
    public UpdateMemoryRuleResult updateMemoryRule(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String ruleId,
            @RequestBody @Valid UpdateMemoryRuleParam body) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateMemoryRule(workspaceId, memoryStoreName, ruleId, AgentCoreDtoMapper.toSdk(body)),
                UpdateMemoryRuleResult.class);
    }

    @Operation(operationId = "deleteMemoryRule", summary = "删除记忆提取规则")
    @DeleteMapping("/{memoryStoreName}/memory-rules/{ruleId}")
    public void deleteMemoryRule(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String ruleId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        agentCoreApiService.deleteMemoryRule(workspaceId, memoryStoreName, ruleId);
    }

    @Operation(operationId = "listMemoryTasks", summary = "查询指定规则的记忆提取任务")
    @GetMapping("/{memoryStoreName}/memory-tasks")
    public AgentCorePageResult<MemoryTaskListItemResult> listMemoryTasks(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @Valid ListMemoryTasksParam request) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.page(
                agentCoreApiService.listMemoryTasks(workspaceId, memoryStoreName, AgentCoreDtoMapper.toSdk(request)),
                MemoryTaskListItemResult.class);
    }

    @Operation(operationId = "retryMemoryTask", summary = "重试失败的记忆提取任务")
    @PostMapping("/{memoryStoreName}/memory-tasks/{taskId}/actions/retry")
    public RetryMemoryTaskResult retryMemoryTask(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String taskId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.retryMemoryTask(workspaceId, memoryStoreName, taskId), RetryMemoryTaskResult.class);
    }

    @Operation(operationId = "revokeMemory", summary = "撤回记忆并保留内容")
    @PostMapping("/{memoryStoreName}/memories/{memoryId}/actions/revoke")
    public void revokeMemory(
            @PathVariable String workspaceId,
            @PathVariable String memoryStoreName,
            @PathVariable String memoryId) {
        assertMemoryStoreAccess(workspaceId, memoryStoreName);
        agentCoreApiService.revokeMemory(workspaceId, memoryStoreName, memoryId);
    }

    private void assertMemoryStoreAccess(String workspaceId, String memoryStoreName) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MEMORY_STORE, memoryStoreName);
    }
}
