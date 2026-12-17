package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.service.AgentAdvancedSettingsService;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.support.enums.AgentAdvancedSettingType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Workspace-scoped advanced setting options prepared by the FunAgent administrator. */
@Tag(name = "Agent 高级配置", description = "获取当前工作空间可选的 Agent 高级配置")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/agent-settings")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreAgentSettingsController {

    private final AgentAdvancedSettingsService agentAdvancedSettingsService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(
            summary = "获取 Agent 高级配置选项",
            description = "ManagedAgent 与 CustomAgent 支持；ExternalAgent 不支持运行环境预配置")
    @GetMapping
    public AgentAdvancedSettingsResult getAgentSettings(
            @PathVariable String workspaceId,
            @RequestParam String agentType) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        return agentAdvancedSettingsService.getSettings(
                workspaceId, AgentAdvancedSettingType.parse(agentType));
    }
}
