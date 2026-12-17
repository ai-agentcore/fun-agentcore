package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.credential.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.credential.*;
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

/** AgentCore Credential APIs. Secret metadata is accepted on writes and omitted from results. */
@Tag(name = "AgentCore Credential", description = "AgentCore Credential 资源 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/credentials")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreCredentialController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(operationId = "listCredentials", summary = "查询 Credential")
    @GetMapping
    public AgentCorePageResult<CredentialListItemResult> listCredentials(
            @PathVariable String workspaceId, @Valid ListCredentialsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.CREDENTIAL);
        AgentCorePageResult<CredentialListItemResult> page = AgentCoreDtoMapper.page(
                agentCoreApiService.listCredentials(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                CredentialListItemResult.class);
        List<CredentialListItemResult> items = page.getItems().stream()
                .filter(item -> allAccess || allowedIds.contains(item.getCredentialId()))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), allAccess ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createCredential", summary = "创建 Credential")
    @PostMapping
    public CreateCredentialResult createCredential(
            @PathVariable String workspaceId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid CreateCredentialParam body) {
        return accessControlService.createCurrentUserResource(
                workspaceId,
                AgentCoreResourceType.CREDENTIAL,
                () -> AgentCoreDtoMapper.result(
                        agentCoreApiService.createCredential(
                                workspaceId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                        CreateCredentialResult.class),
                CreateCredentialResult::getCredentialId,
                CreateCredentialResult::getName);
    }

    @Operation(operationId = "getCredential", summary = "查询 Credential 详情")
    @GetMapping("/{credentialId}")
    public CredentialResult getCredential(
            @PathVariable String workspaceId, @PathVariable String credentialId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CREDENTIAL, credentialId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getCredential(workspaceId, credentialId), CredentialResult.class);
    }

    @Operation(operationId = "updateCredential", summary = "更新 Credential")
    @PutMapping("/{credentialId}")
    public UpdateCredentialResult updateCredential(
            @PathVariable String workspaceId,
            @PathVariable String credentialId,
            @RequestParam(required = false) String clientToken,
            @RequestBody @Valid UpdateCredentialParam body) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CREDENTIAL, credentialId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.updateCredential(
                        workspaceId, credentialId, AgentCoreDtoMapper.toSdk(body, clientToken)),
                UpdateCredentialResult.class);
    }

    @Operation(operationId = "deleteCredential", summary = "删除 Credential")
    @DeleteMapping("/{credentialId}")
    public void deleteCredential(
            @PathVariable String workspaceId, @PathVariable String credentialId) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.CREDENTIAL, credentialId);
        agentCoreApiService.deleteCredential(workspaceId, credentialId);
        accessControlService.removeResource(
                workspaceId, AgentCoreResourceType.CREDENTIAL, credentialId);
    }
}
