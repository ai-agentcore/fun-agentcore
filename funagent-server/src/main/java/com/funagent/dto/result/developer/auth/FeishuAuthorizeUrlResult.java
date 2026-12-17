package com.funagent.dto.result.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "飞书 QR SDK 授权参数：client_id、OAuth redirect_uri、state")
public class FeishuAuthorizeUrlResult {

    @Schema(description = "飞书登录是否已启用且配置完整")
    private Boolean enabled;

    @Schema(description = "飞书应用 App ID（OAuth client_id）")
    private String clientId;

    @Schema(description = "OAuth 回调地址，须与飞书开放平台「重定向 URL」及本次换 token 使用的 redirect_uri 完全一致")
    private String redirectUri;

    @Schema(description = "防 CSRF 的 state，须原样出现在 authorize URL 中")
    private String state;
}
