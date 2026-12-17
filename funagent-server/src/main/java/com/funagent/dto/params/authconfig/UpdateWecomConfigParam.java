package com.funagent.dto.params.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "企业微信登录配置参数（持久化为 sso_protocol_type=WECOM_SSO 的 auth_config 行）")
public class UpdateWecomConfigParam {

    @Schema(description = "是否启用企业微信登录（对应 auth_config.use_sso）")
    private Boolean wecomEnabled;

    @Schema(description = "企业 ID（CorpID），对应 auth_config.corp_id")
    private String wecomCorpId;

    @Schema(description = "应用 ID（AgentID），对应 auth_config.client_id")
    private String wecomAgentId;

    @Schema(description = "应用密钥（Secret），对应 auth_config.client_secret")
    private String wecomSecret;

    @Schema(description = "登录成功后跳转 URL，对应 auth_config.redirect_uri")
    private String redirectUri;
}
