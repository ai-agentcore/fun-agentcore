package com.funagent.dto.result.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "飞书登录配置（sso_protocol_type=FEISHU_SSO 的 auth_config 行）")
public class FeishuConfigResult {

    @Schema(description = "是否启用飞书登录")
    private Boolean feishuEnabled;

    @Schema(description = "飞书应用 App ID")
    private String feishuAppId;

    @Schema(description = "飞书应用 App Secret，返回时脱敏")
    private String feishuAppSecret;

    @Schema(description = "登录成功后跳转前端 URL（非 OAuth 回调）。OAuth 回调请在飞书控制台配置为：{API}/api/developer/auth/feishu-sso/callback")
    private String redirectUri;
}
