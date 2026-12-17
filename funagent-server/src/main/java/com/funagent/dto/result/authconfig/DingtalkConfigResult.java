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
@Schema(description = "钉钉登录配置（sso_protocol_type=DINGTALK_SSO 的 auth_config 行）")
public class DingtalkConfigResult {

    @Schema(description = "是否启用钉钉登录")
    private Boolean dingtalkEnabled;

    @Schema(description = "钉钉应用 AppKey")
    private String dingtalkAppId;

    @Schema(description = "钉钉应用 AppSecret，返回时脱敏")
    private String dingtalkAppSecret;

    @Schema(description = "登录成功后跳转前端 URL。OAuth 回调请在钉钉开放平台配置为：{API}/api/developer/auth/dingtalk-sso/callback")
    private String redirectUri;
}
