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
@Schema(description = "企业微信登录配置（来自 sso_protocol_type=WECOM_SSO 的 auth_config 行）")
public class WecomConfigResult {

    @Schema(description = "是否启用企业微信登录")
    private Boolean wecomEnabled;

    @Schema(description = "企业 ID（CorpID）")
    private String wecomCorpId;

    @Schema(description = "应用 ID（AgentID）")
    private String wecomAgentId;

    @Schema(description = "应用密钥（Secret），返回时脱敏")
    private String wecomSecret;

    @Schema(description = "登录成功后跳转 URL")
    private String redirectUri;

    @Schema(description = "可信域名归属认证：当前 static 目录下最新的 .txt 校验文件名（若有）")
    private String trustedDomainVerifyFile;
}
