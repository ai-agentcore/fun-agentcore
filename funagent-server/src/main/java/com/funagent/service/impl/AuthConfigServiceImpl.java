package com.funagent.service.impl;

import com.funagent.core.constant.SsoProtocolType;
import com.funagent.core.utils.CacheUtil;
import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateDingtalkConfigParam;
import com.funagent.dto.params.authconfig.UpdateFeishuConfigParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.params.authconfig.UpdateWecomConfigParam;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.AuthConfigResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.dto.result.authconfig.DingtalkConfigResult;
import com.funagent.dto.result.authconfig.FeishuConfigResult;
import com.funagent.dto.result.authconfig.WecomConfigResult;
import com.funagent.dto.result.authconfig.WecomTrustedDomainUploadResult;
import com.funagent.entity.AuthConfig;
import com.funagent.repository.AuthConfigRepository;
import com.funagent.service.AuthConfigService;
import com.funagent.service.WecomTrustedDomainVerificationService;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthConfigServiceImpl implements AuthConfigService {

    private final AuthConfigRepository authConfigRepository;
    private final WecomTrustedDomainVerificationService wecomTrustedDomainVerificationService;

    private static final String AUTH_CONFIG_CACHE_KEY = "auth_config";

    private final Cache<String, AuthConfigResult> authConfigCache = CacheUtil.newCache(5);

    @Override
    @Transactional(readOnly = true)
    public AuthConfigResult getAuthConfig() {
        return authConfigCache.get(AUTH_CONFIG_CACHE_KEY, k -> loadAuthConfigResult());
    }

    private AuthConfigResult loadAuthConfigResult() {
        AuthConfig entity =
                authConfigRepository.findFirstByOrderByIdAsc().orElse(null);
        if (entity == null) {
            AuthConfigResult r = defaultResult();
            r.setWecomTrustedDomainVerifyFile(
                    wecomTrustedDomainVerificationService.getCurrentVerificationFileName());
            return r;
        }
        AuthConfigResult result = new AuthConfigResult().convertFrom(entity);
        result.setClientSecret(entity.getClientSecret());
        authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO)
                .ifPresent(we -> {
                    result.setWecomEnabled(Boolean.TRUE.equals(we.getUseSso()));
                    result.setWecomCorpId(we.getCorpId());
                    result.setWecomAgentId(we.getClientId());
                    result.setWecomSecret(maskConfiguredSecret(we.getClientSecret()));
                    result.setWecomRedirectUri(we.getRedirectUri());
                });
        authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO)
                .ifPresent(fs -> {
                    result.setFeishuEnabled(Boolean.TRUE.equals(fs.getUseSso()));
                    result.setFeishuAppId(fs.getClientId());
                    result.setFeishuAppSecret(maskConfiguredSecret(fs.getClientSecret()));
                    result.setFeishuRedirectUri(fs.getRedirectUri());
                });
        authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO)
                .ifPresent(dt -> {
                    result.setDingtalkEnabled(Boolean.TRUE.equals(dt.getUseSso()));
                    result.setDingtalkAppId(dt.getClientId());
                    result.setDingtalkAppSecret(maskConfiguredSecret(dt.getClientSecret()));
                    result.setDingtalkRedirectUri(dt.getRedirectUri());
                });
        result.setWecomTrustedDomainVerifyFile(
                wecomTrustedDomainVerificationService.getCurrentVerificationFileName());
        return result;
    }

    private static String maskConfiguredSecret(String secret) {
        return StringUtils.hasText(secret) ? "********" : null;
    }

    private static String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private WecomConfigResult buildWecomConfigResult(AuthConfig e) {
        return WecomConfigResult.builder()
                .wecomEnabled(Boolean.TRUE.equals(e.getUseSso()))
                .wecomCorpId(e.getCorpId())
                .wecomAgentId(e.getClientId())
                .wecomSecret(maskConfiguredSecret(e.getClientSecret()))
                .redirectUri(e.getRedirectUri())
                .trustedDomainVerifyFile(wecomTrustedDomainVerificationService.getCurrentVerificationFileName())
                .build();
    }

    private AuthConfigResult defaultResult() {
        AuthConfigResult r = new AuthConfigResult();
        r.setAllowUserRegistration(true);
        r.setUseSso(false);
        return r;
    }

    @Override
    @Transactional(readOnly = true)
    public AllowRegistrationResult getAllowUserRegistration() {
        AuthConfigResult full = getAuthConfig();
        return AllowRegistrationResult.builder()
                .allowUserRegistration(full.getAllowUserRegistration() != null ? full.getAllowUserRegistration() : true)
                .build();
    }

    @Override
    public AllowRegistrationResult updateAllowUserRegistration(UpdateAllowRegistrationParam param) {
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        AuthConfig entity = authConfigRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> AuthConfig.builder().allowUserRegistration(true).useSso(false).build());
        entity.setAllowUserRegistration(param.getAllowUserRegistration());
        entity = authConfigRepository.save(entity);
        return AllowRegistrationResult.builder()
                .allowUserRegistration(entity.getAllowUserRegistration())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SsoConfigResult getSsoConfig() {
        AuthConfigResult full = getAuthConfig();
        AuthConfig entity = authConfigRepository.findFirstByOrderByIdAsc().orElse(null);
        String clientSecret = entity != null ? entity.getClientSecret() : null;
        return SsoConfigResult.builder()
                .useSso(full.getUseSso())
                .ssoProtocolType(full.getSsoProtocolType())
                .idpUrl(full.getIdpUrl())
                .entityId(full.getEntityId())
                .clientId(full.getClientId())
                .x509Certificate(full.getX509Certificate())
                .acsUrl(full.getAcsUrl())
                .sloUrl(full.getSloUrl())
                .authorizationUri(full.getAuthorizationUri())
                .tokenUri(full.getTokenUri())
                .scope(full.getScope())
                .issuerUri(full.getIssuerUri())
                .redirectUri(full.getRedirectUri())
                .clientSecret(clientSecret)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public WecomConfigResult getWecomConfig() {
        return authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO)
                .map(this::buildWecomConfigResult)
                .orElseGet(() -> WecomConfigResult.builder()
                        .wecomEnabled(false)
                        .trustedDomainVerifyFile(
                                wecomTrustedDomainVerificationService.getCurrentVerificationFileName())
                        .build());
    }

    @Override
    public WecomConfigResult updateWecomConfig(UpdateWecomConfigParam param) {
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        AuthConfig entity = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO)
                .orElseGet(() ->
                        AuthConfig.builder()
                                .allowUserRegistration(true)
                                .useSso(false)
                                .ssoProtocolType(SsoProtocolType.WECOM_SSO)
                                .build());
        if (param.getWecomEnabled() != null) {
            entity.setUseSso(param.getWecomEnabled());
        }
        if (param.getWecomCorpId() != null) {
            entity.setCorpId(trimOrNull(param.getWecomCorpId()));
        }
        if (param.getWecomAgentId() != null) {
            entity.setClientId(trimOrNull(param.getWecomAgentId()));
        }
        if (param.getWecomSecret() != null) {
            String s = param.getWecomSecret().trim();
            if (s.isEmpty()) {
                entity.setClientSecret(null);
            } else if (!"********".equals(s)) {
                entity.setClientSecret(s);
            }
        }
        if (param.getRedirectUri() != null) {
            entity.setRedirectUri(trimOrNull(param.getRedirectUri()));
        }
        entity.setSsoProtocolType(SsoProtocolType.WECOM_SSO);
        entity = authConfigRepository.save(entity);
        return buildWecomConfigResult(entity);
    }

    @Override
    public WecomTrustedDomainUploadResult uploadWecomTrustedDomainVerificationFile(MultipartFile file) {
        String fileName = wecomTrustedDomainVerificationService.save(file);
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        return new WecomTrustedDomainUploadResult(fileName);
    }

    private FeishuConfigResult buildFeishuConfigResult(AuthConfig e) {
        return FeishuConfigResult.builder()
                .feishuEnabled(Boolean.TRUE.equals(e.getUseSso()))
                .feishuAppId(e.getClientId())
                .feishuAppSecret(maskConfiguredSecret(e.getClientSecret()))
                .redirectUri(e.getRedirectUri())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public FeishuConfigResult getFeishuConfig() {
        return authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO)
                .map(this::buildFeishuConfigResult)
                .orElseGet(() -> FeishuConfigResult.builder().feishuEnabled(false).build());
    }

    @Override
    public FeishuConfigResult updateFeishuConfig(UpdateFeishuConfigParam param) {
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        AuthConfig entity = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO)
                .orElseGet(() ->
                        AuthConfig.builder()
                                .allowUserRegistration(true)
                                .useSso(false)
                                .ssoProtocolType(SsoProtocolType.FEISHU_SSO)
                                .build());
        if (param.getFeishuEnabled() != null) {
            entity.setUseSso(param.getFeishuEnabled());
        }
        if (param.getFeishuAppId() != null) {
            entity.setClientId(trimOrNull(param.getFeishuAppId()));
        }
        if (param.getFeishuAppSecret() != null) {
            String s = param.getFeishuAppSecret().trim();
            if (s.isEmpty()) {
                entity.setClientSecret(null);
            } else if (!"********".equals(s)) {
                entity.setClientSecret(s);
            }
        }
        if (param.getRedirectUri() != null) {
            entity.setRedirectUri(trimOrNull(param.getRedirectUri()));
        }
        entity.setSsoProtocolType(SsoProtocolType.FEISHU_SSO);
        entity = authConfigRepository.save(entity);
        return buildFeishuConfigResult(entity);
    }

    private DingtalkConfigResult buildDingtalkConfigResult(AuthConfig e) {
        return DingtalkConfigResult.builder()
                .dingtalkEnabled(Boolean.TRUE.equals(e.getUseSso()))
                .dingtalkAppId(e.getClientId())
                .dingtalkAppSecret(maskConfiguredSecret(e.getClientSecret()))
                .redirectUri(e.getRedirectUri())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DingtalkConfigResult getDingtalkConfig() {
        return authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO)
                .map(this::buildDingtalkConfigResult)
                .orElseGet(() -> DingtalkConfigResult.builder().dingtalkEnabled(false).build());
    }

    @Override
    public DingtalkConfigResult updateDingtalkConfig(UpdateDingtalkConfigParam param) {
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        AuthConfig entity = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO)
                .orElseGet(() ->
                        AuthConfig.builder()
                                .allowUserRegistration(true)
                                .useSso(false)
                                .ssoProtocolType(SsoProtocolType.DINGTALK_SSO)
                                .build());
        if (param.getDingtalkEnabled() != null) {
            entity.setUseSso(param.getDingtalkEnabled());
        }
        if (param.getDingtalkAppId() != null) {
            entity.setClientId(trimOrNull(param.getDingtalkAppId()));
        }
        if (param.getDingtalkAppSecret() != null) {
            String s = param.getDingtalkAppSecret().trim();
            if (s.isEmpty()) {
                entity.setClientSecret(null);
            } else if (!"********".equals(s)) {
                entity.setClientSecret(s);
            }
        }
        if (param.getRedirectUri() != null) {
            entity.setRedirectUri(trimOrNull(param.getRedirectUri()));
        }
        entity.setSsoProtocolType(SsoProtocolType.DINGTALK_SSO);
        entity = authConfigRepository.save(entity);
        return buildDingtalkConfigResult(entity);
    }

    @Override
    public SsoConfigResult updateSsoConfig(UpdateSsoConfigParam param) {
        authConfigCache.invalidate(AUTH_CONFIG_CACHE_KEY);
        AuthConfig entity = authConfigRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> AuthConfig.builder().allowUserRegistration(true).useSso(false).build());
        if (param.getUseSso() != null) {
            entity.setUseSso(param.getUseSso());
        }
        if (param.getSsoProtocolType() != null) {
            entity.setSsoProtocolType(param.getSsoProtocolType());
        }
        // 字段传入时：空字符串表示用户清空该字段，持久化为 null
        if (param.getIdpUrl() != null) {
            entity.setIdpUrl(param.getIdpUrl().trim().isEmpty() ? null : param.getIdpUrl().trim());
        }
        if (param.getEntityId() != null) {
            entity.setEntityId(param.getEntityId().trim().isEmpty() ? null : param.getEntityId().trim());
        }
        if (param.getX509Certificate() != null) {
            entity.setX509Certificate(param.getX509Certificate().trim().isEmpty() ? null : param.getX509Certificate().trim());
        }
        if (param.getAcsUrl() != null) {
            entity.setAcsUrl(param.getAcsUrl().trim().isEmpty() ? null : param.getAcsUrl().trim());
        }
        if (param.getSloUrl() != null) {
            entity.setSloUrl(param.getSloUrl().trim().isEmpty() ? null : param.getSloUrl().trim());
        }
        if (param.getClientId() != null) {
            entity.setClientId(param.getClientId().trim().isEmpty() ? null : param.getClientId().trim());
        }
        if (param.getAuthorizationUri() != null) {
            entity.setAuthorizationUri(param.getAuthorizationUri().trim().isEmpty() ? null : param.getAuthorizationUri().trim());
        }
        if (param.getTokenUri() != null) {
            entity.setTokenUri(param.getTokenUri().trim().isEmpty() ? null : param.getTokenUri().trim());
        }
        if (param.getClientSecret() != null) {
            entity.setClientSecret(param.getClientSecret().trim().isEmpty() ? null : param.getClientSecret().trim());
        }
        if (param.getScope() != null) {
            entity.setScope(param.getScope().trim().isEmpty() ? null : param.getScope().trim());
        }
        if (param.getIssuerUri() != null) {
            entity.setIssuerUri(param.getIssuerUri().trim().isEmpty() ? null : param.getIssuerUri().trim());
        }
        if (param.getRedirectUri() != null) {
            entity.setRedirectUri(param.getRedirectUri().trim().isEmpty() ? null : param.getRedirectUri().trim());
        }
        entity = authConfigRepository.save(entity);
        return SsoConfigResult.builder()
                .useSso(entity.getUseSso())
                .ssoProtocolType(entity.getSsoProtocolType())
                .idpUrl(entity.getIdpUrl())
                .entityId(entity.getEntityId())
                .clientId(entity.getClientId())
                .x509Certificate(entity.getX509Certificate())
                .acsUrl(entity.getAcsUrl())
                .sloUrl(entity.getSloUrl())
                .authorizationUri(entity.getAuthorizationUri())
                .tokenUri(entity.getTokenUri())
                .scope(entity.getScope())
                .issuerUri(entity.getIssuerUri())
                .redirectUri(entity.getRedirectUri())
                .clientSecret(entity.getClientSecret())
                .build();
    }
}
