package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.dto.result.agentcore.workspace.WorkspaceResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 当前登录用户可操作的 AgentCore Workspace。 */
@Tag(name = "AgentCore Workspace", description = "AgentCore Workspace 查询")
@RestController
@RequestMapping("/developer/workspaces")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreWorkspaceController {

    private final AgentCoreAccessControlService accessControlService;
    private final AgentCoreApiService agentCoreApiService;

    @Operation(
            operationId = "listCurrentUserWorkspaces",
            summary = "查询当前用户的工作空间",
            description = "仅查询 FunAgent 本地直接授权和用户组继承授权，返回当前用户的工作空间及生效访问模式。")
    @GetMapping
    public List<WorkspaceGrantResult> listWorkspaces() {
        return accessControlService.listCurrentUserWorkspaces();
    }

    @Operation(
            operationId = "getCurrentUserWorkspace",
            summary = "查询工作空间详情",
            description = "校验当前用户的工作空间授权后调用 AgentCore GetWorkspace，返回 FunAgent 自有详情 DTO，包含当前网络配置。")
    @GetMapping("/{workspaceId}")
    public WorkspaceResult getWorkspace(@PathVariable String workspaceId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        WorkspaceResult result = AgentCoreDtoMapper.result(
                agentCoreApiService.getWorkspace(workspaceId), WorkspaceResult.class);
        if (result == null || !workspaceId.equals(result.getWorkspaceId())) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "工作空间详情响应无效");
        }
        return result;
    }

    @Operation(
            operationId = "getCurrentUserWorkspaceQuota",
            summary = "查询当前用户的工作空间资源配额",
            description = "按资源类型返回当前用户在指定工作空间中的创建配额、已使用数量和剩余额度。")
    @GetMapping("/{workspaceId}/quota")
    public UserWorkspaceQuotaResult getCurrentUserWorkspaceQuota(
            @PathVariable String workspaceId) {
        return accessControlService.getCurrentUserWorkspaceQuota(workspaceId);
    }
}
