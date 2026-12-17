package com.funagent.config.oauth2;

import com.funagent.entity.AuthConfig;
import com.funagent.repository.AuthConfigRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Provides {@link ClientRegistration} from database (AuthConfig) when SSO is enabled and protocol is OIDC.
 * Used by Spring Security OAuth2 Client for standard OIDC authorization code flow.
 */
@Component
@Primary
@RequiredArgsConstructor
@Slf4j
public class DbBackedClientRegistrationRepository implements ClientRegistrationRepository {

    public static final String REGISTRATION_ID = "funagent-oidc";

    private static final ThreadLocal<String> LAST_BUILD_FAILURE_REASON = new ThreadLocal<>();

    private final AuthConfigRepository authConfigRepository;

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        if (!REGISTRATION_ID.equals(registrationId)) {
            return null;
        }
        LAST_BUILD_FAILURE_REASON.remove();
        return buildFromAuthConfig();
    }

    /**
     * Returns the reason why the last {@link #findByRegistrationId} returned null for {@link #REGISTRATION_ID}.
     * Call this only when findByRegistrationId returned null. Clears the stored reason after reading.
     */
    public String getBuildFailureReason() {
        try {
            return LAST_BUILD_FAILURE_REASON.get();
        } finally {
            LAST_BUILD_FAILURE_REASON.remove();
        }
    }

    /**
     * Builds ClientRegistration from current AuthConfig when useSso=true, protocol is OIDC, and required fields are present.
     * Returns null when SSO is disabled, protocol is not OIDC, or required OIDC fields are missing.
     */
    private ClientRegistration buildFromAuthConfig() {
        AuthConfig config = authConfigRepository.findFirstByOrderByIdAsc().orElse(null);
        if (config == null) {
            LAST_BUILD_FAILURE_REASON.set("未找到认证配置（auth_config 表无记录）");
            return null;
        }
        if (!Boolean.TRUE.equals(config.getUseSso())) {
            LAST_BUILD_FAILURE_REASON.set("请先在管理后台启用 SSO");
            return null;
        }
        if (!"OIDC".equalsIgnoreCase(config.getSsoProtocolType())) {
            LAST_BUILD_FAILURE_REASON.set("SSO 协议需选择 OIDC，当前为：" + (config.getSsoProtocolType() != null ? config.getSsoProtocolType() : "未设置"));
            return null;
        }
        String missing = getMissingOidcFields(config);
        if (missing != null) {
            LAST_BUILD_FAILURE_REASON.set("OIDC 必填项未填写或无效：" + missing);
            log.debug("OIDC SSO enabled but required fields missing: {}", missing);
            return null;
        }

        if (StringUtils.hasText(config.getIssuerUri())) {
            return buildWithIssuer(config);
        }
        return buildWithExplicitEndpoints(config);
    }

    /**
     * Returns null if all required OIDC fields are present; otherwise returns a comma-separated list of missing field names.
     */
    private String getMissingOidcFields(AuthConfig config) {
        List<String> missing = new ArrayList<>();
        if (!StringUtils.hasText(config.getClientId())) missing.add("client_id");
        if (!StringUtils.hasText(config.getClientSecret())) missing.add("client_secret");
        if (!StringUtils.hasText(config.getAuthorizationUri())) missing.add("authorization_uri");
        if (!StringUtils.hasText(config.getTokenUri())) missing.add("token_uri");
        if (!StringUtils.hasText(config.getScope())) {
            missing.add("scope");
        } else if (!config.getScope().toLowerCase().contains("openid")) {
            missing.add("scope（需包含 openid）");
        }
        if (!StringUtils.hasText(config.getRedirectUri())) missing.add("redirect_uri");
        return missing.isEmpty() ? null : String.join("、", missing);
    }

    private ClientRegistration buildWithIssuer(AuthConfig config) {
        return org.springframework.security.oauth2.client.registration.ClientRegistrations
                .fromOidcIssuerLocation(config.getIssuerUri().trim())
                .registrationId(REGISTRATION_ID)
                .clientId(config.getClientId())
                .clientSecret(config.getClientSecret())
                .redirectUri(config.getRedirectUri())
                .scope(parseScopes(config.getScope()))
                .build();
    }

    private ClientRegistration buildWithExplicitEndpoints(AuthConfig config) {
        return ClientRegistration.withRegistrationId(REGISTRATION_ID)
                .clientId(config.getClientId())
                .clientSecret(config.getClientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(config.getRedirectUri())
                .scope(parseScopes(config.getScope()))
                .authorizationUri(config.getAuthorizationUri())
                .tokenUri(config.getTokenUri())
                .build();
    }

    private static List<String> parseScopes(String scope) {
        if (!StringUtils.hasText(scope)) {
            return java.util.Collections.singletonList(OidcScopes.OPENID);
        }
        List<String> list = Stream.of(scope.trim().split("\\s+"))
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
        if (list.stream().noneMatch(s -> OidcScopes.OPENID.equals(s))) {
            list = new ArrayList<>(list);
            list.add(0, OidcScopes.OPENID);
        }
        return list;
    }
}
