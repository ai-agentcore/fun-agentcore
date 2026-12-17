package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.result.developer.acr.AcrImageTagResult;
import com.funagent.dto.result.developer.acr.AcrInstanceResult;
import com.funagent.dto.result.developer.acr.AcrRepositoryResult;
import com.funagent.service.AcrListService;
import com.funagent.service.AgentCoreAccessControlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** ACR image selectors for AgentCore CustomAgent; these are auxiliary APIs, not AgentCore OpenAPI. */
@Tag(name = "AgentCore ACR 辅助资源", description = "AgentCore CustomAgent 镜像选择辅助 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/acr")
@RequiredArgsConstructor
@Validated
@DeveloperAuth
public class DeveloperAgentCoreAcrController {

    private final AcrListService acrListService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(summary = "列出企业版 ACR 实例")
    @GetMapping("/instances")
    public List<AcrInstanceResult> listInstances(@PathVariable String workspaceId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return acrListService.listInstances();
    }

    @Operation(summary = "列出镜像仓库")
    @GetMapping("/repositories")
    public List<AcrRepositoryResult> listRepositories(
            @PathVariable String workspaceId,
            @RequestParam(defaultValue = "enterprise") String instanceType,
            @RequestParam(required = false) String instanceId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return acrListService.listRepositories(instanceType, instanceId);
    }

    @Operation(summary = "列出仓库镜像版本")
    @GetMapping("/tags")
    public List<AcrImageTagResult> listImageTags(
            @PathVariable String workspaceId,
            @RequestParam(defaultValue = "enterprise") String instanceType,
            @RequestParam(required = false) String instanceId,
            @RequestParam(required = false) String repoId,
            @RequestParam(required = false) String repoNamespace,
            @RequestParam(required = false) String repoName) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return acrListService.listImageTags(
                instanceType, instanceId, repoId, repoNamespace, repoName);
    }
}
