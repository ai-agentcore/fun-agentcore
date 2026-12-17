package com.funagent.service.impl;

import com.funagent.core.constant.SsoProtocolType;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.utils.CacheUtil;
import com.funagent.core.utils.PasswordHasher;
import com.funagent.core.utils.SsoJwtUtil;
import com.funagent.core.utils.TokenUtil;
import com.funagent.dto.params.developer.auth.DeveloperLoginParam;
import com.funagent.dto.params.developer.auth.DeveloperRegisterParam;
import com.funagent.dto.params.developer.auth.SendRegisterCodeParam;
import com.funagent.dto.params.developer.auth.DeveloperSsoLoginParam;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.dto.result.developer.auth.DeveloperDetailResult;
import com.funagent.dto.result.developer.auth.DeveloperRegisterResult;
import com.funagent.dto.result.developer.auth.DingtalkAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.FeishuAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcCallbackResult;
import com.funagent.dto.result.developer.auth.WecomAuthorizeUrlResult;
import com.funagent.core.dingtalk.DingTalkOAuthClient;
import com.funagent.core.dingtalk.DingTalkUserProfile;
import com.funagent.core.feishu.FeishuOAuthClient;
import com.funagent.core.feishu.FeishuUserProfile;
import com.funagent.core.wecom.WecomApiClient;
import com.funagent.core.wecom.WecomCachedAccessTokenProvider;
import com.funagent.core.wecom.WecomUserDetail;
import com.funagent.core.wecom.WecomUserIdentity;
import com.funagent.entity.EmailConfig;
import com.funagent.entity.User;
import com.funagent.entity.UserGroup;
import com.funagent.repository.AuthConfigRepository;
import com.funagent.repository.EmailConfigRepository;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserRepository;
import com.funagent.service.DeveloperAuthService;
import com.funagent.service.MailSendService;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.funagent.config.oauth2.DbBackedClientRegistrationRepository;
import com.funagent.config.oauth2.TokenExchangeResponseCaptureHolder;
import com.funagent.entity.AuthConfig;
import com.github.benmanes.caffeine.cache.Cache;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.Base64;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;

import javax.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

@Slf4j
@Service
public class DeveloperAuthServiceImpl implements DeveloperAuthService {

    /** 默认请求的 scope：openid 必选；email 用于邮箱；profile 用于用户姓名（name/given_name/family_name）。用户组需 IdP 支持并在 scope 中申请（如 groups）。 */
    private static final String OIDC_SCOPE = "openid email profile";
    /** state -> redirect_uri (callback URL)，5 分钟过期 */
    private final Cache<String, String> oidcStateCache = CacheUtil.newLRUCache(300);
    /** 企业微信 state -> redirect_uri (callback URL)，5 分钟过期 */
    private final Cache<String, String> wecomStateCache = CacheUtil.newLRUCache(300);
    /** 飞书 OAuth state -> 后端 OAuth 回调完整 URL，5 分钟过期 */
    private final Cache<String, String> feishuStateCache = CacheUtil.newLRUCache(300);
    /** 钉钉 OAuth state -> 后端 OAuth 回调完整 URL，5 分钟过期 */
    private final Cache<String, String> dingtalkStateCache = CacheUtil.newLRUCache(300);
    /** 注册验证码：邮箱 -> 验证码，10 分钟过期 */
    private final Cache<String, String> registerCodeCache = CacheUtil.newLRUCache(600);
    /** 发送限制：邮箱 -> 上次发送时间戳，1 分钟内同一邮箱不可重复发送 */
    private final Cache<String, Long> registerSendLimitCache = CacheUtil.newCache(1);

    private static final int SEND_CODE_COOLDOWN_SECONDS = 60;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CODE_LENGTH = 6;

    /** 写入 {@link com.funagent.entity.User#getSsoId()}，与 OIDC sub 等区分 */
    private static final String WECOM_USER_SSO_PREFIX = "wecom:";

    private static final String FEISHU_USER_SSO_PREFIX = "feishu:";

    private static final String DINGTALK_USER_SSO_PREFIX = "dingtalk:";

    private final UserRepository userRepository;
    private final AuthConfigRepository authConfigRepository;
    private final DbBackedClientRegistrationRepository clientRegistrationRepository;
    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> authorizationCodeTokenResponseClient;
    private final UserGroupRepository userGroupRepository;
    private final EmailConfigRepository emailConfigRepository;
    private final MailSendService mailSendService;
    private final WecomCachedAccessTokenProvider wecomCachedAccessTokenProvider;

    public DeveloperAuthServiceImpl(
            UserRepository userRepository,
            AuthConfigRepository authConfigRepository,
            DbBackedClientRegistrationRepository clientRegistrationRepository,
            OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> authorizationCodeTokenResponseClient,
            UserGroupRepository userGroupRepository,
            EmailConfigRepository emailConfigRepository,
            MailSendService mailSendService,
            WecomCachedAccessTokenProvider wecomCachedAccessTokenProvider) {
        this.userRepository = userRepository;
        this.authConfigRepository = authConfigRepository;
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.authorizationCodeTokenResponseClient = authorizationCodeTokenResponseClient;
        this.userGroupRepository = userGroupRepository;
        this.emailConfigRepository = emailConfigRepository;
        this.mailSendService = mailSendService;
        this.wecomCachedAccessTokenProvider = wecomCachedAccessTokenProvider;
    }

    @Override
    public AuthResult loginByEmail(DeveloperLoginParam param) {
        String email = param.getEmail() != null ? param.getEmail().trim() : "";
        if (!StringUtils.hasText(email)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "邮箱或密码错误");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "邮箱或密码错误"));
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        if (!StringUtils.hasText(user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "邮箱或密码错误");
        }
        if (!PasswordHasher.verify(param.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "邮箱或密码错误");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        return AuthResult.of(token, TokenUtil.getTokenExpiresIn());
    }

    @Override
    public AuthResult loginBySso(DeveloperSsoLoginParam param) {
        if (!StringUtils.hasText(param.getIdToken())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "id_token 不能为空");
        }
        AuthConfig authConfig = authConfigRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置 SSO，请先在系统认证配置中开启并配置 SSO"));
        if (!Boolean.TRUE.equals(authConfig.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "未开启 SSO 单点登录");
        }
        log.info("loginBySso id_token: {}", param.getIdToken());
        JWTClaimsSet claims = verifyIdToken(param.getIdToken(), authConfig);
        log.info("loginBySso claims: {}", claims);
        String sub = SsoJwtUtil.getSubjectOrEmail(claims);
        if (!StringUtils.hasText(sub)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "id_token 中缺少用户标识（sub/email/preferred_username）");
        }
        String email = SsoJwtUtil.getEmail(claims);
        User user = userRepository.findBySsoId(sub).orElse(null);
        if (user == null && StringUtils.hasText(email)) {
            user = userRepository.findByEmail(email).orElse(null);
        }
        if (user == null) {
            if (!Boolean.TRUE.equals(authConfig.getAllowUserRegistration())) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "未找到对应用户且未开放 SSO 自动注册");
            }
            user = createUserFromSsoClaims(sub, email, claims, authConfig);
        } else {
            syncUserFromSsoClaims(user, claims);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        if (!sub.equals(user.getSsoId())) {
            user.setSsoId(sub);
        }
        user.setLastLoginAt(LocalDateTime.now());
        log.info("loginBySso user: {}", user);
        userRepository.save(user);
        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        return AuthResult.of(token, TokenUtil.getTokenExpiresIn());
    }

    /**
     * 根据 IdP 返回的 claims 解析用户组：取 groups/group/member_of/roles 中第一个在本系统存在的用户组名称，否则用默认组。
     */
    private String resolveUserGroupIdFromClaims(JWTClaimsSet claims) {
        UserGroup defaultGroup = userGroupRepository.findFirstByIsDefaultTrue().orElse(null);
        if (defaultGroup == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置默认用户组（is_default=1），无法创建 SSO 用户");
        }
        List<String> groups = SsoJwtUtil.getGroups(claims);
        for (String groupName : groups) {
            if (!StringUtils.hasText(groupName)) continue;
            Optional<UserGroup> ug = userGroupRepository.findByName(groupName.trim());
            if (ug.isPresent()) {
                return ug.get().getId();
            }
        }
        return defaultGroup.getId();
    }

    /** 已有用户登录时，用 id_token 中的姓名、用户组同步到本地（若 IdP 有返回则更新）。 */
    private void syncUserFromSsoClaims(User user, JWTClaimsSet claims) {
        if (user == null || claims == null) return;
        String displayName = SsoJwtUtil.getDisplayName(claims);
        if (StringUtils.hasText(displayName)) {
            if (displayName.length() > 128) displayName = displayName.substring(0, 128);
            user.setDisplayName(displayName);
        }
        String groupId = resolveUserGroupIdFromClaims(claims);
        if (StringUtils.hasText(groupId) && userGroupRepository.findById(groupId).isPresent()) {
            user.setUserGroupId(groupId);
        }
    }

    private User createUserFromSsoClaims(String sub, String email, JWTClaimsSet claims, AuthConfig authConfig) {
        String groupId = resolveUserGroupIdFromClaims(claims != null ? claims : new JWTClaimsSet.Builder().build());
        String name = claims != null ? SsoJwtUtil.getName(claims) : null;
        String nameOrDisplayName = StringUtils.hasText(name) ? name : (claims != null ? SsoJwtUtil.getDisplayName(claims) : null);
        String username = StringUtils.hasText(nameOrDisplayName)
                ? nameOrDisplayName.replaceAll("[^a-zA-Z0-9_-]", "_")
                : ("sso_" + sub.replaceAll("[^a-zA-Z0-9_-]", "_"));
        if (username.length() > 128) {
            username = username.substring(0, 128);
        }
        if (userRepository.existsByUsername(username)) {
            username = "sso_" + sub.replaceAll("[^a-zA-Z0-9_-]", "_") + "_" + System.currentTimeMillis();
            if (username.length() > 128) username = username.substring(0, 128);
        }
        String emailToUse = StringUtils.hasText(email) ? email : (username + "@sso.local");
        if (userRepository.existsByEmail(emailToUse)) {
            emailToUse = "sso_" + System.currentTimeMillis() + "@sso.local";
        }
        String displayName = claims != null ? SsoJwtUtil.getDisplayName(claims) : null;
        if (StringUtils.hasText(displayName) && displayName.length() > 128) {
            displayName = displayName.substring(0, 128);
        }
        if (!StringUtils.hasText(displayName)) {
            displayName = StringUtils.hasText(email) ? email : username;
        }
        return userRepository.save(User.builder()
                .username(username)
                .email(emailToUse)
                .displayName(displayName)
                .ssoId(sub)
                .userGroupId(groupId)
                .status(1)
                .build());
    }

    @Override
    public OidcAuthorizeUrlResult getOidcAuthorizeUrl(String callbackUrl) {
        ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(DbBackedClientRegistrationRepository.REGISTRATION_ID);
        if (registration == null) {
            String reason = clientRegistrationRepository.getBuildFailureReason();
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    StringUtils.hasText(reason) ? reason : "请先配置 SSO（启用 SSO、协议选择 OIDC 并填写必填项）");
        }
        if (!StringUtils.hasText(callbackUrl)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "callbackUrl 不能为空");
        }
        String state = UUID.randomUUID().toString();
        oidcStateCache.put(state, callbackUrl);
        String authorizationUri = registration.getProviderDetails().getAuthorizationUri();
        String scope = registration.getScopes().stream().reduce((a, b) -> a + " " + b).orElse(OIDC_SCOPE);
        String authorizationUrl = authorizationUri
                + (authorizationUri.contains("?") ? "&" : "?")
                + "client_id=" + encode(registration.getClientId())
                + "&redirect_uri=" + encode(callbackUrl)
                + "&response_type=code"
                + "&scope=" + encode(scope)
                + "&state=" + encode(state);
        return OidcAuthorizeUrlResult.builder()
                .authorizationUrl(authorizationUrl)
                .state(state)
                .build();
    }

    @Override
    public OidcCallbackResult handleOidcCallback(String code, String state, String callbackUri) {
        try {
            return handleOidcCallbackInternal(code, state, callbackUri);
        } finally {
            TokenExchangeResponseCaptureHolder.clear();
        }
    }

    private OidcCallbackResult handleOidcCallbackInternal(String code, String state, String callbackUri) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        if (!StringUtils.hasText(state)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 state 参数");
        }
        String storedRedirectUri = oidcStateCache.getIfPresent(state);
        oidcStateCache.invalidate(state);
        if (!StringUtils.hasText(storedRedirectUri)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "state 无效或已过期，请重新发起 SSO 登录");
        }
        if (!StringUtils.hasText(callbackUri)) {
            callbackUri = storedRedirectUri;
        }
        ClientRegistration registration = clientRegistrationRepository.findByRegistrationId(DbBackedClientRegistrationRepository.REGISTRATION_ID);
        if (registration == null) {
            String reason = clientRegistrationRepository.getBuildFailureReason();
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    StringUtils.hasText(reason) ? reason : "请先配置 SSO");
        }
        OAuth2AuthorizationRequest authRequest = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId(registration.getClientId())
                .redirectUri(callbackUri)
                .scopes(registration.getScopes())
                .state(state)
                .build();
        OAuth2AuthorizationResponse authResponse = OAuth2AuthorizationResponse.success(code)
                .redirectUri(callbackUri)
                .state(state)
                .build();
        OAuth2AuthorizationExchange exchange = new OAuth2AuthorizationExchange(authRequest, authResponse);
        OAuth2AuthorizationCodeGrantRequest grantRequest = new OAuth2AuthorizationCodeGrantRequest(registration, exchange);
        OAuth2AccessTokenResponse tokenResponse;
        try {
            tokenResponse = authorizationCodeTokenResponseClient.getTokenResponse(grantRequest);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用 code 换取 token 失败：" + (e.getMessage() != null ? e.getMessage() : "网络或 IdP 错误"));
        }
        if (tokenResponse == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "IdP 未返回有效的 token 响应");
        }
        String idToken = resolveIdTokenAfterCodeExchange(tokenResponse);
        if (!StringUtils.hasText(idToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED,
                    "IdP 响应中缺少 id_token（请确认 scope 含 openid；若 token 接口为 form 返回或非标准字段名，请检查 IdP 文档）");
        }
        AuthConfig authConfig = authConfigRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置 SSO"));
        JWTClaimsSet claims = verifyIdToken(idToken, authConfig);
        String sub = SsoJwtUtil.getSubjectOrEmail(claims);
        if (!StringUtils.hasText(sub)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "id_token 中缺少用户标识");
        }
        String email = SsoJwtUtil.getEmail(claims);
        User user = userRepository.findBySsoId(sub).orElse(null);
        if (user == null && StringUtils.hasText(email)) {
            user = userRepository.findByEmail(email).orElse(null);
        }
        if (user == null) {
            if (!Boolean.TRUE.equals(authConfig.getAllowUserRegistration())) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "未找到对应用户且未开放 SSO 自动注册");
            }
            user = createUserFromSsoClaims(sub, email, claims, authConfig);
        } else {
            syncUserFromSsoClaims(user, claims);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        if (!sub.equals(user.getSsoId())) {
            user.setSsoId(sub);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("handleOidcCallback user: {}", user);

        // 与 loginByEmail 一致：生成 token 与过期时间，由 Controller 写入 Cookie
        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        long expiresIn = TokenUtil.getTokenExpiresIn();
        String postRedirect = authConfig.getRedirectUri() != null ? authConfig.getRedirectUri().trim() : "";
        if (!StringUtils.hasText(postRedirect) || !postRedirect.startsWith("http")) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请配置 SSO 登录成功后的跳转 URL（redirect-uri，需为完整 http(s) 地址）");
        }
        // 从 redirect_uri 解析 scheme、host（及非默认 port），重定向到 {schema}://{hostname}/user/#/square
        String redirectUrl = buildRedirectUrlFromRedirectUri(postRedirect);
        return OidcCallbackResult.builder()
                .redirectUrl(redirectUrl)
                .accessToken(token)
                .expiresIn(expiresIn)
                .build();
    }

    /**
     * 从 Spring 解析的 token 响应与换 token 原始响应体中解析 id_token（支持 id_token / idToken、JSON 与 x-www-form-urlencoded）。
     */
    private String resolveIdTokenAfterCodeExchange(OAuth2AccessTokenResponse tokenResponse) {
        Map<String, Object> additionalParams = tokenResponse.getAdditionalParameters();
        if (additionalParams == null) {
            additionalParams = Collections.emptyMap();
        }
        String idToken = idTokenFromParam(additionalParams.get("id_token"));
        if (!StringUtils.hasText(idToken)) {
            idToken = idTokenFromParam(additionalParams.get("idToken"));
        }
        if (!StringUtils.hasText(idToken)) {
            idToken = idTokenFromParam(additionalParams.get("IdToken"));
        }
        if (!StringUtils.hasText(idToken)) {
            idToken = extractIdTokenFromCapturedTokenResponseBody();
        }
        return idToken;
    }

    private static String idTokenFromParam(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof String) {
            String s = (String) o;
            return StringUtils.hasText(s) ? s : null;
        }
        String s = o.toString();
        return StringUtils.hasText(s) ? s : null;
    }

    private String extractIdTokenFromCapturedTokenResponseBody() {
        TokenExchangeResponseCaptureHolder.Captured cap = TokenExchangeResponseCaptureHolder.get();
        if (cap == null || cap.body == null || cap.body.length == 0) {
            return null;
        }
        String ct = cap.contentType != null ? cap.contentType.toLowerCase() : "";
        if (ct.contains("application/x-www-form-urlencoded")) {
            String fromForm = extractIdTokenFromFormUrlEncoded(cap.body);
            if (StringUtils.hasText(fromForm)) {
                return fromForm;
            }
        }
        try {
            JsonNode root = JSON_MAPPER.readTree(cap.body);
            for (String key : new String[] {"id_token", "idToken", "IdToken"}) {
                JsonNode n = root.get(key);
                if (n != null && n.isTextual()) {
                    String v = n.asText();
                    if (StringUtils.hasText(v)) {
                        return v;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("从 IdP token 原始响应解析 id_token(JSON) 失败: {}", e.getMessage());
        }
        return extractIdTokenFromFormUrlEncoded(cap.body);
    }

    private static String extractIdTokenFromFormUrlEncoded(byte[] body) {
        String raw = new String(body, StandardCharsets.UTF_8);
        for (String pair : raw.split("&")) {
            if (pair.startsWith("id_token=")) {
                return urlDecodeTokenSegment(pair.substring("id_token=".length()));
            }
            if (pair.startsWith("idToken=")) {
                return urlDecodeTokenSegment(pair.substring("idToken=".length()));
            }
        }
        return null;
    }

    private static String urlDecodeTokenSegment(String encoded) {
        if (!StringUtils.hasText(encoded)) {
            return null;
        }
        try {
            return URLDecoder.decode(encoded, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return encoded;
        }
    }

    /**
     * 从配置的 redirect_uri 解析 scheme、host、port，拼接为 {schema}://{hostname}/user/#/square。
     */
    private static String buildRedirectUrlFromRedirectUri(String redirectUri) {
        URI uri;
        try {
            uri = URI.create(redirectUri);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "redirect-uri 格式无效");
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!StringUtils.hasText(scheme) || !StringUtils.hasText(host)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "redirect-uri 需包含有效的 scheme 与 host");
        }
        int port = uri.getPort();
        StringBuilder base = new StringBuilder().append(scheme).append("://").append(host);
        if (port > 0 && !("http".equals(scheme) && port == 80) && !("https".equals(scheme) && port == 443)) {
            base.append(":").append(port);
        }
        return base.append("/user/#/square").toString();
    }

    /** Verify id_token: use issuer_uri or x509 when configured; else use iss from token for OIDC discovery. */
    private JWTClaimsSet verifyIdToken(String idToken, AuthConfig authConfig) {
        try {
            // 1.issuer_uri 解析
            if (StringUtils.hasText(authConfig.getIssuerUri())) {
                String issuerCfg = authConfig.getIssuerUri().trim();
                log.info("verifyIdToken: 步骤1 使用 auth_config.issuer_uri 走 OIDC 验签，issuer={}", issuerCfg);
                JWTClaimsSet claims = decodeWithIssuer(idToken, issuerCfg);
                log.info("verifyIdToken: 步骤1 成功，已得到 JWTClaimsSet");
                return claims;
            }

            // 2.x509_certificate 解析
            log.info("verifyIdToken: 步骤1 跳过（未配置 issuer_uri）");
            if (StringUtils.hasText(authConfig.getX509Certificate())) {
                log.info("verifyIdToken: 步骤2 使用 auth_config.x509_certificate 验签（不记录证书内容）");
                JWTClaimsSet claims = SsoJwtUtil.verifyAndGetClaims(idToken, authConfig.getX509Certificate());
                log.info("verifyIdToken: 步骤2 成功，已得到 JWTClaimsSet");
                return claims;
            }
            log.info("verifyIdToken: 步骤2 跳过（未配置 x509_certificate）");
            // Neither configured: get issuer from id_token and verify via OIDC discovery

            // 3.iss 解析
            log.info("verifyIdToken: 步骤3 尝试从 id_token 解析 iss 并 OIDC discovery 验签");
            
            try {
            String iss = getIssuerFromToken(idToken);
            if (StringUtils.hasText(iss)) {
                log.info("verifyIdToken: 步骤3 解析到 iss={}，开始 decodeWithIssuer", iss.trim());
                JWTClaimsSet claims = decodeWithIssuer(idToken, iss.trim());
                log.info("verifyIdToken: 步骤3 成功，已得到 JWTClaimsSet");
                return claims;
            }
            log.info("verifyIdToken: 步骤3 未从 token 中解析到 iss");
            } catch (Exception e) {
                log.error("verifyIdToken: 步骤3 解析 iss 失败，message={}", e.getMessage());
            }

            // No verification material and no iss in token: decode without verification (insecure; only when both are optional)
            // 4.无验签解析
            log.warn("verifyIdToken: 步骤4 尝试无验签解析（兜底，安全性弱）");
            JWTClaimsSet unverified = parseIdTokenWithoutVerification(idToken);
            if (unverified != null && StringUtils.hasText(SsoJwtUtil.getSubjectOrEmail(unverified))) {
                log.warn("verifyIdToken: 步骤4 成功（未验签），已得到含 sub/email 的 JWTClaimsSet");
                return unverified;
            }
            log.warn("verifyIdToken: 步骤4 失败，无验签解析结果无效或缺少 sub/email");
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请配置 issuer-uri 或 x509 证书以校验 id_token，或确保 id_token 中包含 iss 声明，或提供包含 sub/email 的有效 JWT");
        } catch (BusinessException e) {
            log.info("verifyIdToken: 业务异常，message={}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("id_token 校验失败", e);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "id_token 校验失败");
        }
    }

    private static JWTClaimsSet decodeWithIssuer(String idToken, String issuerUri) {
        org.springframework.security.oauth2.jwt.JwtDecoder decoder =
                org.springframework.security.oauth2.jwt.JwtDecoders.fromOidcIssuerLocation(issuerUri);
        org.springframework.security.oauth2.jwt.Jwt jwt = decoder.decode(idToken);
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder();
        jwt.getClaims().forEach(builder::claim);
        return builder.build();
    }

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    /** Parse id_token (without verification) to get iss claim for discovery. Tries Nimbus first, then raw payload decode. */
    private static String getIssuerFromToken(String idToken) {
        String iss = getIssuerViaNimbus(idToken);
        if (StringUtils.hasText(iss)) {
            return iss;
        }
        return getIssuerFromPayload(idToken);
    }

    private static String getIssuerViaNimbus(String idToken) {
        try {
            SignedJWT parsed = SignedJWT.parse(idToken);
            if (parsed.getJWTClaimsSet() != null) {
                String issuer = parsed.getJWTClaimsSet().getIssuer();
                if (StringUtils.hasText(issuer)) {
                    return issuer;
                }
            }
        } catch (Exception ignored) {
            // fall through to payload decode
        }
        return null;
    }

    /** Decode JWT payload (middle segment) and read iss from JSON. Handles tokens that Nimbus may not parse. */
    private static String getIssuerFromPayload(String idToken) {
        try {
            int secondDot = idToken.indexOf('.', idToken.indexOf('.') + 1);
            if (secondDot <= 0) {
                return null;
            }
            String payloadB64 = idToken.substring(idToken.indexOf('.') + 1, secondDot);
            byte[] decoded = Base64.getUrlDecoder().decode(payloadB64);
            if (decoded == null || decoded.length == 0) {
                return null;
            }
            String payloadJson = new String(decoded, StandardCharsets.UTF_8);
            JsonNode root = JSON_MAPPER.readTree(payloadJson);
            JsonNode issNode = root != null ? root.get("iss") : null;
            if (issNode != null && !issNode.isNull() && !issNode.isMissingNode()) {
                String iss = issNode.asText();
                return StringUtils.hasText(iss) ? iss : null;
            }
        } catch (Exception ignored) {
            // not a JWT or invalid payload
        }
        return null;
    }

    /** Parse JWT and return claims without signature verification. Use only when no issuer_uri/x509 is configured. */
    private static JWTClaimsSet parseIdTokenWithoutVerification(String idToken) {
        try {
            SignedJWT parsed = SignedJWT.parse(idToken);
            return parsed.getJWTClaimsSet();
        } catch (Exception e) {
            return null;
        }
    }

    private static String encode(String value) {
        if (value == null) return "";
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }

    // ---- 飞书登录 ----

    @Override
    public FeishuAuthorizeUrlResult getFeishuAuthorizeUrl(String callbackUrl) {
        AuthConfig feishu =
                authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO).orElse(null);
        if (feishu == null || !Boolean.TRUE.equals(feishu.getUseSso())) {
            return FeishuAuthorizeUrlResult.builder().enabled(false).build();
        }
        if (!StringUtils.hasText(feishu.getClientId()) || !StringUtils.hasText(feishu.getClientSecret())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "飞书登录配置不完整，请联系管理员");
        }
        if (!StringUtils.hasText(callbackUrl)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "callbackUrl 不能为空");
        }
        String state = UUID.randomUUID().toString();
        feishuStateCache.put(state, callbackUrl);
        return FeishuAuthorizeUrlResult.builder()
                .enabled(true)
                .clientId(feishu.getClientId())
                .redirectUri(callbackUrl)
                .state(state)
                .build();
    }

    @Override
    @Transactional
    public OidcCallbackResult handleFeishuSsoCallback(String code, String state, String callbackUri) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        if (!StringUtils.hasText(state)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 state 参数");
        }
        String storedCallbackUri = feishuStateCache.getIfPresent(state);
        feishuStateCache.invalidate(state);
        if (!StringUtils.hasText(storedCallbackUri)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "state 无效或已过期，请重新发起飞书登录");
        }

        AuthConfig feishu = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置飞书登录"));
        if (!Boolean.TRUE.equals(feishu.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "飞书登录未启用");
        }
        if (!StringUtils.hasText(feishu.getClientId()) || !StringUtils.hasText(feishu.getClientSecret())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "飞书登录配置不完整");
        }

        String userAccessToken =
                FeishuOAuthClient.exchangeCodeForUserAccessToken(
                        feishu.getClientId(), feishu.getClientSecret(), code, callbackUri);
        FeishuUserProfile profile = FeishuOAuthClient.fetchUserProfile(userAccessToken);

        AuthConfig policyAuthConfig = authConfigRepository.findFirstByOrderByIdAsc().orElse(feishu);
        User user = resolveFeishuUser(policyAuthConfig, profile);

        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        long expiresIn = TokenUtil.getTokenExpiresIn();

        String postRedirect = feishu.getRedirectUri();
        if (!StringUtils.hasText(postRedirect) || !postRedirect.startsWith("http")) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "请配置飞书登录成功后的跳转 URL（需为完整 http(s) 地址）");
        }
        String redirectUrl = buildRedirectUrlFromRedirectUri(postRedirect);
        return OidcCallbackResult.builder()
                .redirectUrl(redirectUrl)
                .accessToken(token)
                .expiresIn(expiresIn)
                .build();
    }

    private User resolveFeishuUser(AuthConfig policyAuthConfig, FeishuUserProfile profile) {
        String openId = profile.getOpenId();
        if (!StringUtils.hasText(openId)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "飞书未返回有效的 open_id");
        }
        String ssoKey = FEISHU_USER_SSO_PREFIX + openId;
        User user = userRepository.findBySsoId(ssoKey).orElse(null);
        String email = StringUtils.hasText(profile.getEmail()) ? profile.getEmail().trim() : null;
        if (user == null && StringUtils.hasText(email)) {
            user = userRepository.findByEmail(email).orElse(null);
            if (user != null) {
                user.setSsoId(ssoKey);
            }
        }
        if (user == null) {
            if (!Boolean.TRUE.equals(policyAuthConfig.getAllowUserRegistration())) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "未找到对应用户且未开放自动注册，请联系管理员");
            }
            user = createUserFromFeishu(openId, profile);
        } else {
            syncUserFromFeishu(user, profile);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("resolveFeishuUser user: id={}, openId={}", user.getId(), openId);
        return user;
    }

    private User createUserFromFeishu(String openId, FeishuUserProfile profile) {
        UserGroup defaultGroup = userGroupRepository
                .findFirstByIsDefaultTrue()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置默认用户组，无法创建用户"));
        String groupId = defaultGroup.getId();

        String displayName = StringUtils.hasText(profile.getName())
                ? profile.getName()
                : (StringUtils.hasText(profile.getEnName()) ? profile.getEnName() : openId);
        if (displayName.length() > 128) {
            displayName = displayName.substring(0, 128);
        }

        String openIdSafe = "feishu_" + openId.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (openIdSafe.length() > 128) {
            openIdSafe = openIdSafe.substring(0, 128);
        }

        // username：有姓名/英文名时用作文案用户名（可为中文）；否则与原先一致用 openId 派生
        final String primaryForUsername =
                StringUtils.hasText(profile.getName())
                        ? profile.getName().trim()
                        : (StringUtils.hasText(profile.getEnName()) ? profile.getEnName().trim() : "");
        final String username;
        if (StringUtils.hasText(primaryForUsername)) {
            String u =
                    primaryForUsername.length() > 128
                            ? primaryForUsername.substring(0, 128)
                            : primaryForUsername;
            if (userRepository.existsByUsername(u)) {
                u = openIdSafe;
                if (userRepository.existsByUsername(u)) {
                    u = "feishu_" + System.currentTimeMillis();
                    if (u.length() > 128) {
                        u = u.substring(0, 128);
                    }
                }
            }
            username = u;
        } else {
            String u = openIdSafe;
            if (userRepository.existsByUsername(u)) {
                u = "feishu_" + System.currentTimeMillis();
                if (u.length() > 128) {
                    u = u.substring(0, 128);
                }
            }
            username = u;
        }

        // 占位邮箱：勿用 username（可能含中文）；始终用 openId 派生拼接 @feishu.local
        String email = StringUtils.hasText(profile.getEmail())
                ? profile.getEmail().trim()
                : (openIdSafe + "@feishu.local");
        if (userRepository.existsByEmail(email)) {
            email = "feishu_" + System.currentTimeMillis() + "@feishu.local";
        }

        String avatarUrl = StringUtils.hasText(profile.getAvatarUrl()) ? profile.getAvatarUrl() : null;

        return userRepository.save(User.builder()
                .username(username)
                .email(email)
                .displayName(displayName)
                .avatarUrl(avatarUrl)
                .ssoId(FEISHU_USER_SSO_PREFIX + openId)
                .userGroupId(groupId)
                .status(1)
                .build());
    }

    private void syncUserFromFeishu(User user, FeishuUserProfile profile) {
        if (user == null || profile == null) {
            return;
        }
        if (StringUtils.hasText(profile.getName())) {
            String name = profile.getName();
            if (name.length() > 128) {
                name = name.substring(0, 128);
            }
            user.setDisplayName(name);
        } else if (StringUtils.hasText(profile.getEnName())) {
            String en = profile.getEnName();
            if (en.length() > 128) {
                en = en.substring(0, 128);
            }
            user.setDisplayName(en);
        }
        if (StringUtils.hasText(profile.getAvatarUrl())) {
            user.setAvatarUrl(profile.getAvatarUrl());
        }
    }

    // ---- 钉钉登录 ----

    /**
     * 由管理后台配置的门户跳转 URL（与 auth_config.redirect_uri 同源）生成钉钉 OAuth 后端回调完整地址，
     * 须与钉钉开放平台「重定向 URL」一字不差。
     */
    private static String buildDingtalkOAuthCallbackUrlFromPortalRedirect(String portalRedirectUri, String contextPath) {
        if (!StringUtils.hasText(portalRedirectUri) || !portalRedirectUri.trim().startsWith("http")) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER,
                    "请先在管理后台配置钉钉「登录成功后跳转 URL」（完整 http(s) 地址），用于生成 OAuth 回调地址");
        }
        URI uri;
        try {
            uri = URI.create(portalRedirectUri.trim());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉「登录成功后跳转 URL」格式无效");
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!StringUtils.hasText(scheme) || !StringUtils.hasText(host)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉「登录成功后跳转 URL」须包含有效的 scheme 与 host");
        }
        UriComponentsBuilder b = UriComponentsBuilder.newInstance().scheme(scheme).host(host);
        int port = uri.getPort();
        if (port > 0) {
            b.port(port);
        }
        String cp = contextPath != null ? contextPath : "";
        b.path(cp + "/api/developer/auth/dingtalk-sso/callback");
        return b.build().toUriString();
    }

    @Override
    public String buildDingtalkOAuthCallbackUrl(String contextPath) {
        AuthConfig dingtalk =
                authConfigRepository
                        .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置钉钉登录"));
        if (!Boolean.TRUE.equals(dingtalk.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉登录未启用");
        }
        return buildDingtalkOAuthCallbackUrlFromPortalRedirect(dingtalk.getRedirectUri(), contextPath);
    }

    @Override
    public DingtalkAuthorizeUrlResult getDingtalkAuthorizeUrl(String contextPath) {
        AuthConfig dingtalk =
                authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO).orElse(null);
        if (dingtalk == null || !Boolean.TRUE.equals(dingtalk.getUseSso())) {
            return DingtalkAuthorizeUrlResult.builder().enabled(false).build();
        }
        if (!StringUtils.hasText(dingtalk.getClientId()) || !StringUtils.hasText(dingtalk.getClientSecret())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉登录配置不完整，请联系管理员");
        }
        String callbackUrl = buildDingtalkOAuthCallbackUrlFromPortalRedirect(dingtalk.getRedirectUri(), contextPath);
        String state = UUID.randomUUID().toString();
        dingtalkStateCache.put(state, callbackUrl);
        return DingtalkAuthorizeUrlResult.builder()
                .enabled(true)
                .clientId(dingtalk.getClientId())
                .redirectUri(callbackUrl)
                .state(state)
                .build();
    }

    @Override
    @Transactional
    public OidcCallbackResult handleDingtalkSsoCallback(String code, String authCode, String state, String callbackUri) {
        String effectiveCode = StringUtils.hasText(code) ? code : authCode;
        if (!StringUtils.hasText(effectiveCode)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        if (!StringUtils.hasText(state)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 state 参数");
        }
        String storedCallbackUri = dingtalkStateCache.getIfPresent(state);
        dingtalkStateCache.invalidate(state);
        if (!StringUtils.hasText(storedCallbackUri)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "state 无效或已过期，请重新发起钉钉登录");
        }

        AuthConfig dingtalk = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.DINGTALK_SSO)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置钉钉登录"));
        if (!Boolean.TRUE.equals(dingtalk.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉登录未启用");
        }
        if (!StringUtils.hasText(dingtalk.getClientId()) || !StringUtils.hasText(dingtalk.getClientSecret())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "钉钉登录配置不完整");
        }

        String userAccessToken =
                DingTalkOAuthClient.exchangeCodeForUserAccessToken(
                        dingtalk.getClientId(), dingtalk.getClientSecret(), effectiveCode);
        DingTalkUserProfile profile = DingTalkOAuthClient.fetchCurrentUserProfile(userAccessToken);

        AuthConfig policyAuthConfig = authConfigRepository.findFirstByOrderByIdAsc().orElse(dingtalk);
        User user = resolveDingtalkUser(policyAuthConfig, profile);

        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        long expiresIn = TokenUtil.getTokenExpiresIn();

        String postRedirect = dingtalk.getRedirectUri();
        if (!StringUtils.hasText(postRedirect) || !postRedirect.startsWith("http")) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "请配置钉钉登录成功后的跳转 URL（需为完整 http(s) 地址）");
        }
        String redirectUrl = buildRedirectUrlFromRedirectUri(postRedirect);
        return OidcCallbackResult.builder()
                .redirectUrl(redirectUrl)
                .accessToken(token)
                .expiresIn(expiresIn)
                .build();
    }

    private User resolveDingtalkUser(AuthConfig policyAuthConfig, DingTalkUserProfile profile) {
        String unionId = profile.getUnionId();
        String openId = profile.getOpenId();
        String externalKey = StringUtils.hasText(unionId) ? unionId : openId;
        if (!StringUtils.hasText(externalKey)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "钉钉未返回有效的 unionId/openId");
        }
        String ssoKey = DINGTALK_USER_SSO_PREFIX + externalKey;
        User user = userRepository.findBySsoId(ssoKey).orElse(null);
        String email = StringUtils.hasText(profile.getEmail()) ? profile.getEmail().trim() : null;
        if (user == null && StringUtils.hasText(email)) {
            user = userRepository.findByEmail(email).orElse(null);
            if (user != null) {
                user.setSsoId(ssoKey);
            }
        }
        if (user == null) {
            if (!Boolean.TRUE.equals(policyAuthConfig.getAllowUserRegistration())) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "未找到对应用户且未开放自动注册，请联系管理员");
            }
            user = createUserFromDingtalk(externalKey, profile);
        } else {
            syncUserFromDingtalk(user, profile);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        user.setLastLoginAt(LocalDateTime.now());

        log.info("resolveDingtalkUser user: {}", user);
        userRepository.save(user);

        log.info("resolveDingtalkUser user: id={}, externalKey={}", user.getId(), externalKey);
        return user;
    }

    private User createUserFromDingtalk(String externalKey, DingTalkUserProfile profile) {
        UserGroup defaultGroup = userGroupRepository
                .findFirstByIsDefaultTrue()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置默认用户组，无法创建用户"));
        String groupId = defaultGroup.getId();

        String displayName = StringUtils.hasText(profile.getNick())
                ? profile.getNick()
                : externalKey;
        if (displayName.length() > 128) {
            displayName = displayName.substring(0, 128);
        }

        String externalKeySafe = "dingtalk_" + externalKey.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (externalKeySafe.length() > 128) {
            externalKeySafe = externalKeySafe.substring(0, 128);
        }

        // username：有昵称时用昵称（可为中文）；否则与原先一致用 externalKey 派生
        final String primaryForUsername =
                StringUtils.hasText(profile.getNick()) ? profile.getNick().trim() : "";
        final String username;
        if (StringUtils.hasText(primaryForUsername)) {
            String u =
                    primaryForUsername.length() > 128
                            ? primaryForUsername.substring(0, 128)
                            : primaryForUsername;
            if (userRepository.existsByUsername(u)) {
                u = externalKeySafe;
                if (userRepository.existsByUsername(u)) {
                    u = "dingtalk_" + System.currentTimeMillis();
                    if (u.length() > 128) {
                        u = u.substring(0, 128);
                    }
                }
            }
            username = u;
        } else {
            String u = externalKeySafe;
            if (userRepository.existsByUsername(u)) {
                u = "dingtalk_" + System.currentTimeMillis();
                if (u.length() > 128) {
                    u = u.substring(0, 128);
                }
            }
            username = u;
        }

        // 占位邮箱：勿用 username（可能含中文）；始终用 externalKey 派生拼接 @dingtalk.local
        String email = StringUtils.hasText(profile.getEmail())
                ? profile.getEmail().trim()
                : (externalKeySafe + "@dingtalk.local");
        if (userRepository.existsByEmail(email)) {
            email = "dingtalk_" + System.currentTimeMillis() + "@dingtalk.local";
        }

        String avatarUrl = StringUtils.hasText(profile.getAvatarUrl()) ? profile.getAvatarUrl() : null;

        return userRepository.save(User.builder()
                .username(username)
                .email(email)
                .displayName(displayName)
                .avatarUrl(avatarUrl)
                .ssoId(DINGTALK_USER_SSO_PREFIX + externalKey)
                .userGroupId(groupId)
                .status(1)
                .build());
    }

    private void syncUserFromDingtalk(User user, DingTalkUserProfile profile) {
        if (user == null || profile == null) {
            return;
        }
        if (StringUtils.hasText(profile.getNick())) {
            String name = profile.getNick();
            if (name.length() > 128) {
                name = name.substring(0, 128);
            }
            user.setDisplayName(name);
        }
        if (StringUtils.hasText(profile.getAvatarUrl())) {
            user.setAvatarUrl(profile.getAvatarUrl());
        }
    }

    // ---- 企业微信登录 ----

    @Override
    public WecomAuthorizeUrlResult getWecomAuthorizeUrl(String callbackUrl) {
        AuthConfig wecom =
                authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO).orElse(null);
        if (wecom == null || !Boolean.TRUE.equals(wecom.getUseSso())) {
            return WecomAuthorizeUrlResult.builder().enabled(false).build();
        }
        if (!StringUtils.hasText(wecom.getCorpId()) || !StringUtils.hasText(wecom.getClientId())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业微信登录配置不完整，请联系管理员");
        }
        if (!StringUtils.hasText(callbackUrl)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "callbackUrl 不能为空");
        }
        String state = UUID.randomUUID().toString();
        wecomStateCache.put(state, callbackUrl);
        String authorizationUrl = "https://login.work.weixin.qq.com/wwlogin/sso/login"
                + "?login_type=CorpApp"
                + "&appid=" + encode(wecom.getCorpId())
                + "&agentid=" + encode(wecom.getClientId())
                + "&redirect_uri=" + encode(callbackUrl)
                + "&state=" + encode(state);
        return WecomAuthorizeUrlResult.builder()
                .authorizationUrl(authorizationUrl)
                .state(state)
                .enabled(true)
                .corpId(wecom.getCorpId())
                .agentId(wecom.getClientId())
                .redirectUri(callbackUrl)
                .build();
    }

    @Override
    @Transactional
    public OidcCallbackResult handleWecomCallback(String code, String state, String callbackUri) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        if (!StringUtils.hasText(state)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 state 参数");
        }
        String storedCallbackUri = wecomStateCache.getIfPresent(state);
        wecomStateCache.invalidate(state);
        if (!StringUtils.hasText(storedCallbackUri)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "state 无效或已过期，请重新发起企业微信登录");
        }

        AuthConfig wecom = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置企业微信登录"));
        if (!Boolean.TRUE.equals(wecom.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业微信登录未启用");
        }

        String corpId = wecom.getCorpId();
        String secret = wecom.getClientSecret();
        if (!StringUtils.hasText(corpId) || !StringUtils.hasText(secret)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业微信登录配置不完整");
        }

        AuthConfig policyAuthConfig =
                authConfigRepository.findFirstByOrderByIdAsc().orElse(wecom);
        User user = resolveWecomUser(policyAuthConfig, corpId, secret, code);

        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        long expiresIn = TokenUtil.getTokenExpiresIn();

        String postRedirect = wecom.getRedirectUri();
        if (!StringUtils.hasText(postRedirect) || !postRedirect.startsWith("http")) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    "请配置企业微信登录成功后的跳转 URL（需为完整 http(s) 地址）");
        }
        String redirectUrl = buildRedirectUrlFromRedirectUri(postRedirect);
        return OidcCallbackResult.builder()
                .redirectUrl(redirectUrl)
                .accessToken(token)
                .expiresIn(expiresIn)
                .build();
    }

    @Override
    @Transactional
    public AuthResult handleWecomCodeLogin(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }

        AuthConfig wecom = authConfigRepository
                .findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置企业微信登录"));
        if (!Boolean.TRUE.equals(wecom.getUseSso())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业微信登录未启用");
        }

        String corpId = wecom.getCorpId();
        String secret = wecom.getClientSecret();
        if (!StringUtils.hasText(corpId) || !StringUtils.hasText(secret)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业微信登录配置不完整");
        }

        AuthConfig policyAuthConfig =
                authConfigRepository.findFirstByOrderByIdAsc().orElse(wecom);
        User user = resolveWecomUser(policyAuthConfig, corpId, secret, code);

        String token = TokenUtil.generateDeveloperToken(String.valueOf(user.getId()));
        long expiresIn = TokenUtil.getTokenExpiresIn();
        return AuthResult.of(token, expiresIn);
    }

    @Override
    public ResponseEntity<String> handleWecomSsoCallback(
            HttpServletRequest request, String code, String state) {
        logWecomSsoCallbackRequest(request, code, state);
        AuthConfig wecom =
                authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO).orElse(null);
        if (wecom == null
                || !StringUtils.hasText(wecom.getCorpId())
                || !StringUtils.hasText(wecom.getClientSecret())) {
            return ResponseEntity.badRequest().body("WeCom SSO is not configured");
        }
        if (!StringUtils.hasText(code)) {
            return ResponseEntity.badRequest().body("missing code");
        }
        try {
            String accessToken =
                    wecomCachedAccessTokenProvider.getAccessToken(wecom.getCorpId(), wecom.getClientSecret());
            WecomUserIdentity identity = WecomApiClient.getUserIdentity(accessToken, code);
            log.info(
                    "WeCom SSO callback identity: userId={}, openId={}, effectiveId={}",
                    identity.getUserId(),
                    identity.getOpenId(),
                    identity.getEffectiveId());
            return ResponseEntity.ok("ok");
        } catch (BusinessException e) {
            log.warn("WeCom SSO callback failed: {}", e.getMessage());
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    private static void logWecomSsoCallbackRequest(
            HttpServletRequest request, String code, String state) {
        Map<String, String> headers = new LinkedHashMap<>();
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String n = names.nextElement();
            String v = request.getHeader(n);
            if (n != null
                    && (n.equalsIgnoreCase("cookie") || n.equalsIgnoreCase("authorization"))) {
                v = StringUtils.hasText(v) ? "[present]" : v;
            }
            headers.put(n, v);
        }
        log.info(
                "WeCom SSO callback request: method={}, requestURI={}, queryString={}, code={}, state={}, headers={}, parameterMap={}",
                request.getMethod(),
                request.getRequestURI(),
                request.getQueryString(),
                code,
                state,
                headers,
                request.getParameterMap());
    }

    /**
     * 企业微信登录核心逻辑：用 code 换取用户身份，关联或创建本系统用户。
     * 被 handleWecomCallback 和 handleWecomCodeLogin 共同复用。
     */
    private User resolveWecomUser(AuthConfig policyAuthConfig, String corpId, String secret, String code) {
        String accessToken = wecomCachedAccessTokenProvider.getAccessToken(corpId, secret);

        WecomUserIdentity identity = WecomApiClient.getUserIdentity(accessToken, code);
        String wecomUserId = identity.getEffectiveId();
        if (!StringUtils.hasText(wecomUserId)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "企业微信未返回有效的用户标识");
        }

        WecomUserDetail userDetail = null;
        if (StringUtils.hasText(identity.getUserId())) {
            try {
                userDetail = WecomApiClient.getUserDetail(accessToken, identity.getUserId());
            } catch (Exception e) {
                log.warn("获取企业微信用户详情失败，将使用基本信息: {}", e.getMessage());
            }
        }

        String ssoKey = WECOM_USER_SSO_PREFIX + wecomUserId;
        User user = userRepository.findBySsoId(ssoKey).orElse(null);
        if (user == null && userDetail != null && StringUtils.hasText(userDetail.getEmail())) {
            user = userRepository.findByEmail(userDetail.getEmail()).orElse(null);
            if (user != null) {
                user.setSsoId(ssoKey);
            }
        }
        if (user == null) {
            if (!Boolean.TRUE.equals(policyAuthConfig.getAllowUserRegistration())) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "未找到对应用户且未开放自动注册，请联系管理员");
            }
            user = createUserFromWecom(wecomUserId, userDetail);
        } else {
            syncUserFromWecom(user, userDetail);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("resolveWecomUser user: id={}, wecomUserId={}", user.getId(), wecomUserId);
        return user;
    }

    private User createUserFromWecom(String wecomUserId, WecomUserDetail detail) {
        UserGroup defaultGroup = userGroupRepository.findFirstByIsDefaultTrue()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "未配置默认用户组，无法创建用户"));
        String groupId = defaultGroup.getId();

        String displayName = detail != null && StringUtils.hasText(detail.getName())
                ? detail.getName() : wecomUserId;
        if (displayName.length() > 128) {
            displayName = displayName.substring(0, 128);
        }

        String username = "wecom_" + wecomUserId.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (username.length() > 128) {
            username = username.substring(0, 128);
        }
        if (userRepository.existsByUsername(username)) {
            username = "wecom_" + System.currentTimeMillis();
            if (username.length() > 128) username = username.substring(0, 128);
        }

        String email = detail != null && StringUtils.hasText(detail.getEmail())
                ? detail.getEmail() : (username + "@wecom.local");
        if (userRepository.existsByEmail(email)) {
            email = "wecom_" + System.currentTimeMillis() + "@wecom.local";
        }

        String avatarUrl = detail != null ? detail.getAvatarUrl() : null;

        return userRepository.save(User.builder()
                .username(username)
                .email(email)
                .displayName(displayName)
                .avatarUrl(avatarUrl)
                .ssoId(WECOM_USER_SSO_PREFIX + wecomUserId)
                .userGroupId(groupId)
                .status(1)
                .build());
    }

    private void syncUserFromWecom(User user, WecomUserDetail detail) {
        if (user == null || detail == null) return;
        if (StringUtils.hasText(detail.getName())) {
            String name = detail.getName();
            if (name.length() > 128) name = name.substring(0, 128);
            user.setDisplayName(name);
        }
        if (StringUtils.hasText(detail.getAvatarUrl())) {
            user.setAvatarUrl(detail.getAvatarUrl());
        }
    }

    @Override
    public void sendRegisterCode(SendRegisterCodeParam param) {
        String email = param.getEmail() != null ? param.getEmail().trim() : "";
        if (!StringUtils.hasText(email)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "邮箱不能为空");
        }
        // 发送频率限制：同一邮箱 60 秒内只能请求一次
        Long lastSendAt = registerSendLimitCache.getIfPresent(email);
        if (lastSendAt != null) {
            long elapsed = (System.currentTimeMillis() - lastSendAt) / 1000;
            int waitSeconds = Math.max(0, SEND_CODE_COOLDOWN_SECONDS - (int) elapsed);
            if (waitSeconds > 0) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "发送过于频繁，请 " + waitSeconds + " 秒后再试");
            }
        }
        AuthConfig authConfig = authConfigRepository.findFirstByOrderByIdAsc().orElse(null);
        if (authConfig == null || !Boolean.TRUE.equals(authConfig.getAllowUserRegistration())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "当前不允许用户注册");
        }
        EmailConfig emailConfig = emailConfigRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "邮件服务未配置，无法发送验证码"));
        if (!StringUtils.hasText(emailConfig.getSmtpHost())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "邮件服务未配置，无法发送验证码");
        }
        String code = generateNumericCode(CODE_LENGTH);
        registerCodeCache.put(email, code);
        registerSendLimitCache.put(email, System.currentTimeMillis());
        String subject = "注册验证码";
        String body = "您的注册验证码为：" + code + "，有效期 10 分钟，请勿泄露。";
        try {
            mailSendService.sendMail(email, subject, body, emailConfig);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "验证码发送失败：" + (e.getMessage() != null ? e.getMessage() : "请稍后重试"));
        }
    }

    @Override
    public DeveloperRegisterResult register(DeveloperRegisterParam param) {
        String email = param.getEmail() != null ? param.getEmail().trim() : "";
        if (!StringUtils.hasText(email)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "邮箱不能为空");
        }
        String inputCode = param.getVerificationCode() != null ? param.getVerificationCode().trim() : "";
        if (!StringUtils.hasText(inputCode)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "验证码不能为空");
        }
        String storedCode = registerCodeCache.getIfPresent(email);
        if (!StringUtils.hasText(storedCode) || !storedCode.equals(inputCode)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "验证码错误或已失效，请重新获取");
        }
        registerCodeCache.invalidate(email);

        if (userRepository.findByEmail(email).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "该邮箱已注册");
        }

        String userGroupId = param.getUserGroupId();
        if (!StringUtils.hasText(userGroupId)) {
            // 默认用户组：user_group 表中 is_default = true 的记录
            UserGroup defaultGroup = userGroupRepository.findFirstByIsDefaultTrue()
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "系统中无默认用户组，请指定用户组"));
            userGroupId = defaultGroup.getId();
        } else {
            if (!userGroupRepository.findById(userGroupId).isPresent()) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "用户组不存在");
            }
        }

        String username = email;
        if (userRepository.existsByUsername(username)) {
            username = "user_" + System.currentTimeMillis();
            if (username.length() > 128) username = username.substring(0, 128);
        }
        String name = param.getName() != null ? param.getName().trim() : "";
        if (name.length() > 128) name = name.substring(0, 128);

        User user = userRepository.save(User.builder()
                .username(username)
                .email(email)
                .displayName(StringUtils.hasText(name) ? name : username)
                .passwordHash(PasswordHasher.hash(param.getPassword()))
                .userGroupId(userGroupId)
                .status(1)
                .build());
        return DeveloperRegisterResult.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .build();
    }

    @Override
    public DeveloperDetailResult getCurrentUserDetail(HttpServletRequest request) {
        String token = TokenUtil.getTokenFromRequest(request);
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        com.funagent.support.User tokenUser;
        try {
            tokenUser = TokenUtil.parseUser(token);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        if (tokenUser == null || !StringUtils.hasText(tokenUser.getUserId())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        User user = userRepository.findById(tokenUser.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "用户不存在"));
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        String userName = StringUtils.hasText(user.getDisplayName()) ? user.getDisplayName() : user.getUsername();
        return DeveloperDetailResult.builder()
                .id(user.getId())
                .userName(userName)
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .userGroupId(user.getUserGroupId())
                .status(user.getStatus())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreateAt())
                .build();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void updatePassword(HttpServletRequest request, String newPassword) {
        String token = TokenUtil.getTokenFromRequest(request);
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        com.funagent.support.User tokenUser;
        try {
            tokenUser = TokenUtil.parseUser(token);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        if (tokenUser == null || !StringUtils.hasText(tokenUser.getUserId())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        User user = userRepository.findById(tokenUser.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "用户不存在"));
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号已禁用");
        }
        user.setPasswordHash(PasswordHasher.hash(newPassword));
        userRepository.save(user);
    }

    private static String generateNumericCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
