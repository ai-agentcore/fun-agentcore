package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.params.authconfig.UpdateDingtalkConfigParam;
import com.funagent.dto.params.authconfig.UpdateFeishuConfigParam;
import com.funagent.dto.params.authconfig.UpdateWecomConfigParam;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.AuthConfigResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.dto.result.authconfig.DingtalkConfigResult;
import com.funagent.dto.result.authconfig.FeishuConfigResult;
import com.funagent.dto.result.authconfig.WecomConfigResult;
import com.funagent.dto.result.authconfig.WecomTrustedDomainUploadResult;
import com.funagent.service.AuthConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "登录认证配置", description = "系统登录与认证相关配置（是否允许注册、SSO 等）")
@RestController
@RequestMapping("/auth-config")
@RequiredArgsConstructor
@Validated
public class AuthConfigController {

    private final AuthConfigService authConfigService;

    @Operation(summary = "获取当前认证配置")
    @GetMapping
    @AdminAuth
    public AuthConfigResult getAuthConfig() {
        return authConfigService.getAuthConfig();
    }

    @Operation(summary = "更新用户注册登录配置")
    @PutMapping("/allow-registration")
    @AdminAuth
    public AllowRegistrationResult updateAllowUserRegistration(@RequestBody @Valid UpdateAllowRegistrationParam param) {
        return authConfigService.updateAllowUserRegistration(param);
    }

    @Operation(summary = "更新 SSO 单点登录配置")
    @PutMapping("/sso")
    @AdminAuth
    public SsoConfigResult updateSsoConfig(@RequestBody @Valid UpdateSsoConfigParam param) {
        return authConfigService.updateSsoConfig(param);
    }

    @Operation(summary = "获取企业微信登录配置")
    @GetMapping("/wecom")
    @AdminAuth
    public WecomConfigResult getWecomConfig() {
        return authConfigService.getWecomConfig();
    }

    @Operation(summary = "更新企业微信登录配置")
    @PutMapping("/wecom")
    @AdminAuth
    public WecomConfigResult updateWecomConfig(@RequestBody @Valid UpdateWecomConfigParam param) {
        return authConfigService.updateWecomConfig(param);
    }

    @Operation(
            summary = "获取飞书登录配置",
            description = "OAuth 回调 URL 须在飞书开放平台配置为：{网关}/api/developer/auth/feishu-sso/callback；本处 redirect_uri 为登录成功后跳转前端的地址。")
    @GetMapping("/feishu")
    @AdminAuth
    public FeishuConfigResult getFeishuConfig() {
        return authConfigService.getFeishuConfig();
    }

    @Operation(summary = "更新飞书登录配置")
    @PutMapping("/feishu")
    @AdminAuth
    public FeishuConfigResult updateFeishuConfig(@RequestBody @Valid UpdateFeishuConfigParam param) {
        return authConfigService.updateFeishuConfig(param);
    }

    @Operation(
            summary = "获取钉钉登录配置",
            description =
                    "本处 redirect_uri 为登录成功后跳转前端的地址，且与对外访问 scheme/host 一致，用于生成 OAuth 回调（{同域}/api/developer/auth/dingtalk-sso/callback）。"
                            + "请在钉钉开放平台将重定向 URL 配置为与系统生成一致的后端回调地址。")
    @GetMapping("/dingtalk")
    @AdminAuth
    public DingtalkConfigResult getDingtalkConfig() {
        return authConfigService.getDingtalkConfig();
    }

    @Operation(summary = "更新钉钉登录配置")
    @PutMapping("/dingtalk")
    @AdminAuth
    public DingtalkConfigResult updateDingtalkConfig(@RequestBody @Valid UpdateDingtalkConfigParam param) {
        return authConfigService.updateDingtalkConfig(param);
    }

    @Operation(summary = "上传企业微信可信域名归属认证文件（须为 WW_*.txt，正文写入 web_properties，多机共享）")
    @PostMapping(value = "/wecom/trusted-domain-verify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @AdminAuth
    public WecomTrustedDomainUploadResult uploadWecomTrustedDomainVerify(
            @RequestParam("file") MultipartFile file) {
        return authConfigService.uploadWecomTrustedDomainVerificationFile(file);
    }
}
