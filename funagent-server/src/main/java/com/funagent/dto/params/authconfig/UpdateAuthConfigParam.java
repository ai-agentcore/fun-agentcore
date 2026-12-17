package com.funagent.dto.params.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
@ValidAuthConfigWhenSso
@Schema(description = "认证配置：是否允许注册、是否启用 SSO；启用 SSO 时需填写 OIDC 必填项（与开发者 SSO 登录流程一致）")
public class UpdateAuthConfigParam {

    @NotNull
    @Schema(description = "是否允许用户注册", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean allowUserRegistration;

    @NotNull
    @Schema(description = "是否启用 SSO 单点登录；为 true 时 OIDC 需填 client-id、authorization-uri、token-uri、scope、redirect-uri、client_secret", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean useSso;

    @Schema(description = "SSO 协议类型，仅支持 OIDC")
    private String ssoProtocolType;
    @Schema(description = "Identity Provider (IdP) URL（SAML）")
    private String idpUrl;
    @Schema(description = "Entity ID（SAML）")
    private String entityId;
    @Schema(description = "OIDC client-id，启用 SSO 且协议为 OIDC 时必填")
    private String clientId;
    @Schema(description = "X.509 证书（可选，无默认值，用于 id_token 验签）")
    private String x509Certificate;
    @Schema(description = "ACS URL（SAML）")
    private String acsUrl;
    @Schema(description = "SLO URL（单点登出，SAML）")
    private String sloUrl;
    @Schema(description = "OIDC client_secret，启用 SSO 且协议为 OIDC 时必填")
    private String clientSecret;
    @Schema(description = "OIDC authorization-uri，启用 SSO 且协议为 OIDC 时必填")
    private String authorizationUri;
    @Schema(description = "OIDC token-uri，启用 SSO 且协议为 OIDC 时必填")
    private String tokenUri;
    @Schema(description = "OIDC scope，至少含 openid；建议含 profile 以获取用户姓名（name/given_name/family_name）；用户组需 IdP 在 id_token 中返回 groups/group 等 claim（如 Keycloak 可配 scope=groups）")
    private String scope;
    @Schema(description = "OIDC issuer-uri（可选）")
    private String issuerUri;
    @Schema(description = "OIDC redirect-uri（登录后跳转 URL），启用 SSO 且协议为 OIDC 时必填")
    private String redirectUri;
}
