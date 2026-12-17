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
@Schema(description = "OIDC 回调结果：跳转 URL 及本系统 token，供设置 Cookie 并重定向")
public class OidcCallbackResult {

    @Schema(description = "登录成功后跳转的前端 URL（可含 access_token 等 fragment）")
    private String redirectUrl;

    @Schema(description = "本系统访问令牌，需写入 Cookie")
    private String accessToken;

    @Schema(description = "令牌过期时间（秒）")
    private Long expiresIn;
}
