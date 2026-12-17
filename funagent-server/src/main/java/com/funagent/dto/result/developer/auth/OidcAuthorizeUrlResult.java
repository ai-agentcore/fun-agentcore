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
@Schema(description = "OIDC 授权码流：前端跳转到 authorizationUrl，IdP 回调后带 state 请求后端 /developer/auth/sso/callback")
public class OidcAuthorizeUrlResult {

    @Schema(description = "IdP 授权页面 URL，前端需重定向用户到此 URL")
    private String authorizationUrl;

    @Schema(description = "state 参数，回调时需原样带回以校验")
    private String state;
}
