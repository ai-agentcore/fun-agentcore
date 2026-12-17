package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.adminsettings.UpdateAgentAdvancedSettingsParam;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.dto.params.adminsettings.UpdateEmailConfigParam;
import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.result.admin.AdminOverviewResult;
import com.funagent.dto.result.admin.AnnouncementItemResult;
import com.funagent.dto.result.admin.VersionResult;
import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.dto.result.adminsettings.CredentialsConfigResult;
import com.funagent.dto.result.adminsettings.DatabaseConfigResult;
import com.funagent.dto.result.adminsettings.EmailConfigResult;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.service.AdminEmailSettingsService;
import com.funagent.service.AdminOverviewService;
import com.funagent.service.AgentAdvancedSettingsService;
import com.funagent.service.AnnouncementService;
import com.funagent.service.AuthConfigService;
import com.funagent.service.CredentialsConfigService;
import com.funagent.service.DatabaseConfigService;
import com.funagent.service.VersionService;
import com.funagent.support.enums.AgentAdvancedSettingType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "系统", description = "系统概览、版本、公告、邮件、AgentCore 凭证、数据库和认证设置")
@RestController
@RequestMapping("/system")
@RequiredArgsConstructor
@AdminAuth
public class SystemController {

    private final AdminOverviewService adminOverviewService;
    private final VersionService versionService;
    private final AnnouncementService announcementService;
    private final AdminEmailSettingsService adminEmailSettingsService;
    private final CredentialsConfigService credentialsConfigService;
    private final DatabaseConfigService databaseConfigService;
    private final AuthConfigService authConfigService;
    private final AgentAdvancedSettingsService agentAdvancedSettingsService;

    @Operation(
            operationId = "getSystemOverview",
            summary = "查询系统概览",
            description = "查询 FunAgent 用户、用户组和工作空间等管理数据的汇总统计。")
    @GetMapping("/overview")
    public AdminOverviewResult getOverview() {
        return adminOverviewService.getOverview();
    }

    @Operation(
            operationId = "getSystemVersion",
            summary = "查询版本信息",
            description = "查询当前 FunAgent 服务的版本信息。")
    @GetMapping("/version")
    public List<VersionResult> getVersion() {
        return versionService.getVersion();
    }

    @Operation(
            operationId = "listSystemAnnouncements",
            summary = "查询系统公告",
            description = "查询当前 FunAgent 服务展示的公告列表。")
    @GetMapping("/announcements")
    public List<AnnouncementItemResult> getAnnouncements() {
        return announcementService.getAnnouncements();
    }

    @Operation(
            operationId = "getSystemEmailConfig",
            summary = "查询邮件配置",
            description = "查询系统邮件发送配置；敏感字段按管理端配置规则返回。")
    @GetMapping("/settings/email")
    public EmailConfigResult getEmailConfig() {
        return adminEmailSettingsService.getEmailConfig();
    }

    @Operation(
            operationId = "updateSystemEmailConfig",
            summary = "更新邮件配置",
            description = "更新系统用于注册、通知等场景的邮件发送配置。")
    @PutMapping("/settings/email")
    public EmailConfigResult updateEmailConfig(@RequestBody @Valid UpdateEmailConfigParam param) {
        return adminEmailSettingsService.updateEmailConfig(param);
    }

    @Operation(
            operationId = "sendSystemTestEmail",
            summary = "发送测试邮件",
            description = "使用当前邮件配置发送测试邮件；to 为空时按系统配置选择测试收件人。")
    @PostMapping("/settings/email/test")
    public void sendTestEmail(@RequestParam(required = false) String to) {
        adminEmailSettingsService.sendTestEmail(to);
    }

    @Operation(
            operationId = "getAgentCoreCredentialsConfig",
            summary = "查询 AgentCore SDK 凭证配置",
            description = "查询 FunAgent 调用 AgentCore SDK 使用的凭证配置，密钥按脱敏规则返回。")
    @GetMapping("/settings/credentials")
    public CredentialsConfigResult getCredentials() {
        return credentialsConfigService.getCredentials();
    }

    @Operation(
            operationId = "updateAgentCoreCredentialsConfig",
            summary = "更新 AgentCore SDK 凭证配置",
            description = "更新 FunAgent 调用 AgentCore SDK 使用的 AK、SK 和可选 STS Token，并刷新客户端缓存。")
    @PutMapping("/settings/credentials")
    public void updateCredentials(@RequestBody @Valid UpdateCredentialsParam param) {
        credentialsConfigService.updateCredentials(param);
    }

    @Operation(
            operationId = "getSystemDatabaseConfig",
            summary = "查询数据库配置",
            description = "查询当前 FunAgent 本地数据库连接的非敏感配置信息。")
    @GetMapping("/settings/database")
    public DatabaseConfigResult getDatabaseConfig() {
        return databaseConfigService.getDatabaseConfig();
    }

    @Operation(
            operationId = "getAllowUserRegistration",
            summary = "查询用户注册开关",
            description = "查询系统是否允许用户自行注册。")
    @GetMapping("/settings/auth/registration")
    public AllowRegistrationResult getAllowUserRegistration() {
        return authConfigService.getAllowUserRegistration();
    }

    @Operation(
            operationId = "updateAllowUserRegistration",
            summary = "更新用户注册开关",
            description = "启用或关闭用户自行注册能力。")
    @PutMapping("/settings/auth/registration")
    public AllowRegistrationResult updateAllowUserRegistration(
            @RequestBody @Valid UpdateAllowRegistrationParam param) {
        return authConfigService.updateAllowUserRegistration(param);
    }

    @Operation(
            operationId = "getSystemSsoConfig",
            summary = "查询 SSO 配置",
            description = "查询当前系统的 SSO 登录配置，敏感字段按脱敏规则返回。")
    @GetMapping("/settings/auth/sso")
    public SsoConfigResult getSsoConfig() {
        return authConfigService.getSsoConfig();
    }

    @Operation(
            operationId = "updateSystemSsoConfig",
            summary = "更新 SSO 配置",
            description = "更新当前系统的 SSO 登录配置。")
    @PutMapping("/settings/auth/sso")
    public SsoConfigResult updateSsoConfig(@RequestBody @Valid UpdateSsoConfigParam param) {
        return authConfigService.updateSsoConfig(param);
    }

    @Operation(
            operationId = "getAgentAdvancedSettings",
            summary = "查询 Agent 高级配置选项",
            description = "按 AgentCore 工作空间和 Agent 类型查询管理员预配置；ExternalAgent 不支持")
    @GetMapping("/workspaces/{workspaceId}/agent-settings")
    public AgentAdvancedSettingsResult getAgentAdvancedSettings(
            @PathVariable String workspaceId,
            @RequestParam String agentType) {
        return agentAdvancedSettingsService.getSettings(
                workspaceId, AgentAdvancedSettingType.parse(agentType));
    }

    @Operation(
            operationId = "updateAgentAdvancedSettings",
            summary = "更新 Agent 高级配置选项",
            description = "按 AgentCore 工作空间和 Agent 类型保存管理员预配置；ExternalAgent 不支持")
    @PutMapping("/workspaces/{workspaceId}/agent-settings")
    public AgentAdvancedSettingsResult updateAgentAdvancedSettings(
            @PathVariable String workspaceId,
            @RequestParam String agentType,
            @RequestBody @Valid UpdateAgentAdvancedSettingsParam param) {
        return agentAdvancedSettingsService.updateSettings(
                workspaceId, AgentAdvancedSettingType.parse(agentType), param);
    }
}
