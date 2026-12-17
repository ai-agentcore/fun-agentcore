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
@Schema(description = "SSO 单点登录配置")
public class SsoConfigResult {

    @Schema(description = "是否启用单点登录")
    private Boolean useSso;
    @Schema(description = "SSO 协议类型，仅支持 OIDC")
    private String ssoProtocolType;
    @Schema(description = "Identity Provider (IdP) URL（SAML）")
    private String idpUrl;
    @Schema(description = "Entity ID（SAML）")
    private String entityId;
    @Schema(description = "OIDC client-id")
    private String clientId;
    @Schema(description = "X.509 证书（可选，无默认值）")
    private String x509Certificate;
    @Schema(description = "ACS URL（SAML）")
    private String acsUrl;
    @Schema(description = "SLO URL（单点登出，SAML）")
    private String sloUrl;
    @Schema(description = "OIDC 授权端点 URL（authorization-uri）")
    private String authorizationUri;
    @Schema(description = "OIDC Token 端点 URL（token-uri）")
    private String tokenUri;
    @Schema(description = "OIDC client_secret（用于 code 换 token）")
    private String clientSecret;
    @Schema(description = "OIDC scope")
    private String scope;
    @Schema(description = "OIDC issuer-uri")
    private String issuerUri;
    @Schema(description = "OIDC 登录成功后跳转 URL（redirect-uri）")
    private String redirectUri;
}
