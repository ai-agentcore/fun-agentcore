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
@Schema(description = "钉钉 DTFrameLogin：client_id、OAuth redirect_uri（后端回调）、state")
public class DingtalkAuthorizeUrlResult {

    @Schema(description = "钉钉登录是否已启用且配置完整")
    private Boolean enabled;

    @Schema(description = "钉钉应用 Client ID（AppKey）")
    private String clientId;

    @Schema(description = "OAuth 回调地址，须与钉钉开放平台「回调域名」及 DTFrameLogin 换 token 一致")
    private String redirectUri;

    @Schema(description = "防 CSRF 的 state")
    private String state;
}
