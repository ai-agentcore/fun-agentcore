package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.result.agentcore.access.SystemResourceQuotaDefaultsResult;
import com.funagent.service.AgentCoreAccessControlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AgentCore 资源配额设置")
@RestController
@RequestMapping("/system/settings/resource-quota-defaults")
@RequiredArgsConstructor
@AdminAuth
public class ResourceQuotaSettingsController {

    private final AgentCoreAccessControlService accessControlService;

    @Operation(summary = "查询 AgentCore 资源类型系统默认配额")
    @GetMapping
    public SystemResourceQuotaDefaultsResult getDefaults() {
        return accessControlService.getSystemResourceQuotaDefaults();
    }

    @Operation(summary = "增量更新 AgentCore 资源类型系统默认配额")
    @PatchMapping
    public SystemResourceQuotaDefaultsResult updateDefaults(
            @RequestBody @Valid UpdateUserWorkspaceQuotaParam param) {
        return accessControlService.updateSystemResourceQuotaDefaults(param);
    }
}
