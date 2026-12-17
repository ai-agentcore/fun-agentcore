package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.endpoint.GetServiceEndpointApiKeyParam;
import com.funagent.dto.params.agentcore.endpoint.ListServiceEndpointsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointApiKeyResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointListItemResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointResult;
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
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/** AgentCore ServiceEndpoint read APIs and the isolated sensitive API-key operation. */
@Tag(name = "AgentCore ServiceEndpoint", description = "AgentCore ServiceEndpoint 查询")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/service-endpoints")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreServiceEndpointController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(operationId = "listServiceEndpoints", summary = "查询 ServiceEndpoint",
            description = "指定 agentId 时，拥有该 Agent 权限的用户可查看其调用端点元数据；不返回 API Key。未指定 Agent 时按端点资源授权筛选。")
    @GetMapping
    public AgentCorePageResult<ServiceEndpointListItemResult> listServiceEndpoints(
            @PathVariable String workspaceId, @Valid ListServiceEndpointsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.SERVICE_ENDPOINT);
        String agentId = StringUtils.hasText(request.getAgentId()) ? request.getAgentId().trim() : null;
        boolean agentAccess = agentId != null && !allAccess && hasAgentAccess(workspaceId, agentId);
        var sdkRequest = AgentCoreDtoMapper.toSdk(request);
        sdkRequest.setAgentId(agentId);
        AgentCorePageResult<ServiceEndpointListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listServiceEndpoints(
                        workspaceId, sdkRequest),
                ServiceEndpointListItemResult.class);
        List<ServiceEndpointListItemResult> items = page.getItems().stream()
                .filter(item -> agentId == null || (item.getTarget() != null
                        && agentId.equals(item.getTarget().getAgentId())))
                .filter(item -> allAccess || agentAccess || allowedIds.contains(item.getServiceEndpointId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(),
                (allAccess || agentAccess) && items.size() == page.getItems().size()
                        ? page.getTotalCount() : null);
    }

    @Operation(operationId = "getServiceEndpoint", summary = "查询 ServiceEndpoint 详情")
    @GetMapping("/{serviceEndpointId}")
    public ServiceEndpointResult getServiceEndpoint(
            @PathVariable String workspaceId, @PathVariable String serviceEndpointId) {
        assertServiceEndpointAccess(workspaceId, serviceEndpointId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getServiceEndpoint(workspaceId, serviceEndpointId),
                ServiceEndpointResult.class);
    }

    @Operation(operationId = "getServiceEndpointApiKey", summary = "获取 ServiceEndpoint API Key")
    @PostMapping("/{serviceEndpointId}/api-key/get")
    public ResponseEntity<ServiceEndpointApiKeyResult> getServiceEndpointApiKey(
            @PathVariable String workspaceId, @PathVariable String serviceEndpointId) {
        assertServiceEndpointAccess(workspaceId, serviceEndpointId);
        ServiceEndpointApiKeyResult result = AgentCoreDtoMapper.result(
                agentCoreApiService.getServiceEndpointApiKey(
                        workspaceId,
                        serviceEndpointId,
                        AgentCoreDtoMapper.toSdk(new GetServiceEndpointApiKeyParam())),
                ServiceEndpointApiKeyResult.class);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    private void assertServiceEndpointAccess(String workspaceId, String serviceEndpointId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.SERVICE_ENDPOINT, serviceEndpointId);
    }

    private boolean hasAgentAccess(String workspaceId, String agentId) {
        return List.of(AgentCoreResourceType.MANAGED_AGENT, AgentCoreResourceType.CUSTOM_AGENT,
                        AgentCoreResourceType.EXTERNAL_AGENT).stream()
                .anyMatch(type -> accessControlService.getCurrentUserEffectiveResourceIds(workspaceId, type)
                        .contains(agentId));
    }
}
