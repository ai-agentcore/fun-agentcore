package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.codepackage.GetAgentCodePackageUploadUrlParam;
import com.funagent.dto.params.agentcore.codepackage.ValidateAgentCodePackageFromOssParam;
import com.funagent.dto.result.agentcore.codepackage.AgentCodePackageUploadUrlResult;
import com.funagent.dto.result.agentcore.codepackage.ValidateAgentCodePackageFromOssResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** AgentCore CustomAgent code-package upload preparation and validation APIs. */
@Tag(name = "AgentCore Agent Code Package", description = "AgentCore Agent 代码包 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/agent-code-packages")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreCodePackageController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(operationId = "getAgentCodePackageUploadUrl", summary = "获取 Agent 代码包上传地址")
    @PostMapping("/upload-url")
    public AgentCodePackageUploadUrlResult getUploadUrl(
            @PathVariable String workspaceId,
            @RequestBody @Valid GetAgentCodePackageUploadUrlParam body) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getAgentCodePackageUploadUrl(
                        workspaceId, AgentCoreDtoMapper.toSdk(body)),
                AgentCodePackageUploadUrlResult.class);
    }

    @Operation(operationId = "validateAgentCodePackageFromOss", summary = "校验 Agent 代码包")
    @PostMapping("/validate-from-oss")
    public ValidateAgentCodePackageFromOssResult validateFromOss(
            @PathVariable String workspaceId,
            @RequestBody @Valid ValidateAgentCodePackageFromOssParam body) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.validateAgentCodePackageFromOss(
                        workspaceId, AgentCoreDtoMapper.toSdk(body)),
                ValidateAgentCodePackageFromOssResult.class);
    }
}
