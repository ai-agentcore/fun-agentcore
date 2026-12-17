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
@Schema(description = "企业微信授权 URL 结果")
public class WecomAuthorizeUrlResult {

    @Schema(description = "企业微信授权页面 URL，前端可重定向用户到此 URL 完成授权")
    private String authorizationUrl;

    @Schema(description = "state 参数，回调时需原样带回以校验")
    private String state;

    @Schema(description = "企业微信登录是否已启用")
    private Boolean enabled;

    @Schema(description = "企业 CorpID，前端 JSSDK 内嵌扫码面板使用")
    private String corpId;

    @Schema(description = "应用 AgentID，前端 JSSDK 内嵌扫码面板使用")
    private String agentId;

    @Schema(description = "企业微信回调地址，前端 JSSDK 内嵌扫码面板使用")
    private String redirectUri;
}
