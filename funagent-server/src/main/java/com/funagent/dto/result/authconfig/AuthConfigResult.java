package com.funagent.dto.result.authconfig;

import com.funagent.dto.converter.OutputConverter;
import com.funagent.entity.AuthConfig;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AuthConfigResult implements OutputConverter<AuthConfigResult, AuthConfig> {

    private String id;
    private Boolean allowUserRegistration;
    private Boolean useSso;
    private String ssoProtocolType;
    private String idpUrl;
    private String entityId;
    private String clientId;
    private String x509Certificate;
    private String acsUrl;
    private String sloUrl;
    private String authorizationUri;
    private String tokenUri;
    private String scope;
    private String issuerUri;
    private String redirectUri;
    private String clientSecret;
    private Boolean wecomEnabled;
    private String wecomCorpId;
    private String wecomAgentId;
    private String wecomSecret;
    private String wecomRedirectUri;
    /** 可信域名归属认证：已上传到 static 目录的校验文件名（若有） */
    private String wecomTrustedDomainVerifyFile;

    private Boolean feishuEnabled;
    private String feishuAppId;
    private String feishuAppSecret;
    private String feishuRedirectUri;

    private Boolean dingtalkEnabled;
    private String dingtalkAppId;
    private String dingtalkAppSecret;
    private String dingtalkRedirectUri;

    private LocalDateTime createAt;
    private LocalDateTime updatedAt;
}
