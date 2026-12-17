package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.model.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.model.*;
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

/** AgentCore ModelConnection and Model resource APIs. */
@Tag(name = "AgentCore Model", description = "AgentCore 模型连接与模型资源 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreModelController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(operationId = "listModelConnections", summary = "查询 ModelConnection")
    @GetMapping("/model-connections")
    public AgentCorePageResult<ModelConnectionListItemResult> listModelConnections(
            @PathVariable String workspaceId, @Valid ListModelConnectionsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MODEL_CONNECTION);
        AgentCorePageResult<ModelConnectionListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listModelConnections(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ModelConnectionListItemResult.class);
        List<ModelConnectionListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getConnectionId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createModelConnection", summary = "创建 ModelConnection")
    @PostMapping("/model-connections")
    public CreateModelConnectionResult createModelConnection(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateModelConnectionParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MODEL_CONNECTION,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createModelConnection(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateModelConnectionResult.class),
                CreateModelConnectionResult::getConnectionId,
                CreateModelConnectionResult::getName);
    }

    @Operation(operationId = "getModelConnection", summary = "查询 ModelConnection 详情")
    @GetMapping("/model-connections/{connectionId}")
    public ModelConnectionResult getModelConnection(
            @PathVariable String workspaceId, @PathVariable String connectionId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL_CONNECTION, connectionId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getModelConnection(workspaceId, connectionId),
                ModelConnectionResult.class);
    }

    @Operation(operationId = "updateModelConnection", summary = "更新 ModelConnection")
    @PatchMapping("/model-connections/{connectionId}")
    public UpdateModelConnectionResult updateModelConnection(
            @PathVariable String workspaceId,
            @PathVariable String connectionId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateModelConnectionParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL_CONNECTION, connectionId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateModelConnection(
                        workspaceId, connectionId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateModelConnectionResult.class);
    }

    @Operation(operationId = "deleteModelConnection", summary = "删除 ModelConnection")
    @DeleteMapping("/model-connections/{connectionId}")
    public void deleteModelConnection(
            @PathVariable String workspaceId, @PathVariable String connectionId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL_CONNECTION, connectionId);
        agentCoreApiService.deleteModelConnection(workspaceId, connectionId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.MODEL_CONNECTION, connectionId);
    }

    @Operation(operationId = "listModels", summary = "查询 Model")
    @GetMapping("/models")
    public AgentCorePageResult<ModelListItemResult> listModels(
            @PathVariable String workspaceId, @Valid ListModelsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.MODEL);
        AgentCorePageResult<ModelListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listModels(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                ModelListItemResult.class);
        List<ModelListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getModelId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createModel", summary = "创建 Model")
    @PostMapping("/models")
    public CreateModelResult createModel(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateModelParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.MODEL,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createModel(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateModelResult.class),
                CreateModelResult::getModelId,
                CreateModelResult::getModelName);
    }

    @Operation(operationId = "getModel", summary = "查询 Model 详情")
    @GetMapping("/models/{modelId}")
    public ModelResult getModel(
            @PathVariable String workspaceId, @PathVariable String modelId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL, modelId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getModel(workspaceId, modelId), ModelResult.class);
    }

    @Operation(operationId = "updateModel", summary = "更新 Model")
    @PatchMapping("/models/{modelId}")
    public UpdateModelResult updateModel(
            @PathVariable String workspaceId,
            @PathVariable String modelId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateModelParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL, modelId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateModel(
                        workspaceId, modelId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateModelResult.class);
    }

    @Operation(operationId = "deleteModel", summary = "删除 Model")
    @DeleteMapping("/models/{modelId}")
    public void deleteModel(@PathVariable String workspaceId, @PathVariable String modelId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.MODEL, modelId);
        agentCoreApiService.deleteModel(workspaceId, modelId);
        accessControlService.removeResource(workspaceId, AgentCoreResourceType.MODEL, modelId);
    }
}
