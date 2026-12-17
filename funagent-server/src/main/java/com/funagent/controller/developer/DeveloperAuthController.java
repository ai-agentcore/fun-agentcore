package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.constant.CommonConstants;
import com.funagent.core.utils.TokenUtil;
import com.funagent.dto.params.developer.auth.DeveloperLoginParam;
import com.funagent.dto.params.developer.auth.DeveloperRegisterParam;
import com.funagent.dto.params.developer.auth.SendRegisterCodeParam;
import com.funagent.dto.params.developer.auth.DeveloperSsoLoginParam;
import com.funagent.dto.params.developer.auth.UpdateDeveloperPasswordParam;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.dto.result.developer.auth.DeveloperDetailResult;
import com.funagent.dto.result.developer.auth.DeveloperRegisterResult;
import com.funagent.dto.result.developer.auth.LoginSuccessResult;
import com.funagent.dto.result.developer.auth.DingtalkAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.FeishuAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcCallbackResult;
import com.funagent.service.DeveloperAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@Tag(name = "开发者-认证", description = "用户登录（邮箱密码 / SSO）、用户注册、退出登录")
@RestController
@RequestMapping("/developer")
@RequiredArgsConstructor
@Validated
public class DeveloperAuthController {

    private static final int COOKIE_MAX_AGE_SECONDS = 7 * 24 * 3600; // 7 days, will be capped by token expiry

    private final DeveloperAuthService developerAuthService;

    @Operation(summary = "邮箱+密码登录", description = "登录成功后 token 写入 Cookie（auth_token），后续请求携带该 Cookie 即可鉴权；响应 body 为统一格式，data 为 {\"message\": \"login success\"}，前端通过 code 判断是否成功")
    @PostMapping("/login")
    public LoginSuccessResult loginByEmail(
            @RequestBody @Valid DeveloperLoginParam param,
            HttpServletResponse response) {
        AuthResult result = developerAuthService.loginByEmail(param);
        addAuthTokenCookie(response, result.getAccessToken(), result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS);
        return LoginSuccessResult.builder().message("login success").build();
    }

    @Operation(summary = "SSO 登录（前端已拿到 id_token 时调用）", description = "登录成功后 token 写入 Cookie（auth_token），后续请求携带该 Cookie 即可鉴权")
    @PostMapping("/login/sso")
    public AuthResult loginBySso(
            @RequestBody @Valid DeveloperSsoLoginParam param,
            HttpServletResponse response) {
        AuthResult result = developerAuthService.loginBySso(param);
        addAuthTokenCookie(response, result.getAccessToken(), result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS);
        return result;
    }

    @Operation(summary = "OIDC 授权码流：获取 IdP 授权 URL", description = "前端重定向用户到返回的 authorizationUrl，IdP 登录后会回调到本系统的 /developer/auth/sso/callback。若已通过账号密码登录则返回 authorizationUrl=null，前端无需跳转 IdP")
    @GetMapping("/auth/sso/authorize")
    public OidcAuthorizeUrlResult getOidcAuthorizeUrl(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return OidcAuthorizeUrlResult.builder().authorizationUrl(null).state(null).build();
        }
        String callbackUrl = buildCallbackUrl(request);
        return developerAuthService.getOidcAuthorizeUrl(callbackUrl);
    }

    @Operation(
            summary = "企业微信 SSO 调试回调",
            description =
                    "接收企业微信重定向的 code/state；记录请求头与参数，使用缓存的 access_token 调用 getuserinfo 并打日志（用于联调）")
    @GetMapping("/auth/wecom-sso/callback")
    public org.springframework.http.ResponseEntity<String> wecomSsoCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request) {
        return developerAuthService.handleWecomSsoCallback(request, code, state);
    }

    @Operation(
            summary = "飞书网页 SSO：获取 QR SDK 参数",
            description =
                    "返回 client_id、OAuth redirect_uri（须与飞书开放平台配置的后端回调一致，形如 .../api/developer/auth/feishu-sso/callback）、state。"
                        + "若已通过账号密码登录则返回 enabled=false 且各字段为空。")
    @GetMapping("/auth/feishu/authorize")
    public FeishuAuthorizeUrlResult getFeishuAuthorizeUrl(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return FeishuAuthorizeUrlResult.builder()
                    .enabled(false)
                    .clientId(null)
                    .redirectUri(null)
                    .state(null)
                    .build();
        }
        String callbackUrl = buildFeishuCallbackUrl(request);
        return developerAuthService.getFeishuAuthorizeUrl(callbackUrl);
    }

    @Operation(
            summary = "钉钉扫码 SSO：获取 DTFrameLogin 参数",
            description =
                    "返回 client_id、OAuth redirect_uri（由管理后台「登录成功后跳转 URL」解析对外域名生成，须与钉钉开放平台登记的后端回调一致，形如 .../api/developer/auth/dingtalk-sso/callback）、state。"
                            + "若已通过账号密码登录则返回 enabled=false 且各字段为空。")
    @GetMapping("/auth/dingtalk/authorize")
    public DingtalkAuthorizeUrlResult getDingtalkAuthorizeUrl(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return DingtalkAuthorizeUrlResult.builder()
                    .enabled(false)
                    .clientId(null)
                    .redirectUri(null)
                    .state(null)
                    .build();
        }
        return developerAuthService.getDingtalkAuthorizeUrl(request.getContextPath());
    }

    @Operation(
            summary = "钉钉 OAuth 回调",
            description =
                    "钉钉携带 code（或 authCode）与 state 重定向到此 URL；后端换 token、拉取用户信息、写入 Cookie 后 302 到管理后台配置的「登录成功后跳转 URL」")
    @GetMapping("/auth/dingtalk-sso/callback")
    public org.springframework.http.ResponseEntity<?> dingtalkSsoCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String authCode,
            @RequestParam(required = false) String state,
            @RequestParam(required = false, defaultValue = "false") boolean ajax,
            HttpServletRequest request,
            HttpServletResponse response) {
        String callbackUri = developerAuthService.buildDingtalkOAuthCallbackUrl(request.getContextPath());

        OidcCallbackResult result =
                developerAuthService.handleDingtalkSsoCallback(code, authCode, state, callbackUri);
        int maxAge = result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS;
        addAuthTokenCookie(response, result.getAccessToken(), maxAge);
        if (ajax) {
            return org.springframework.http.ResponseEntity.ok(result);
        }
        return org.springframework.http.ResponseEntity.status(302)
                .location(java.net.URI.create(result.getRedirectUrl()))
                .build();
    }

    @Operation(
            summary = "飞书 OAuth 回调",
            description =
                    "飞书携带 code 与 state 重定向到此 URL；后端换 user_access_token、拉取用户信息、写入 Cookie 后 302 到管理后台配置的「登录成功后跳转 URL」")
    @GetMapping("/auth/feishu-sso/callback")
    public org.springframework.http.ResponseEntity<Void> feishuSsoCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request,
            HttpServletResponse response) {
        String callbackUri = buildFeishuCallbackUrl(request);
        OidcCallbackResult result = developerAuthService.handleFeishuSsoCallback(code, state, callbackUri);
        int maxAge = result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS;
        addAuthTokenCookie(response, result.getAccessToken(), maxAge);
        return org.springframework.http.ResponseEntity.status(302)
                .location(java.net.URI.create(result.getRedirectUrl()))
                .build();
    }

    @Operation(summary = "OIDC 授权码流：IdP 回调入口", description = "IdP 携带 code 与 state 重定向到此 URL，后端用 code 换 token、写入 Cookie（与邮箱登录一致）后重定向到配置的前端 URL")
    @GetMapping("/auth/sso/callback")
    public org.springframework.http.ResponseEntity<Void> oidcCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request,
            HttpServletResponse response) {
        String callbackUri = buildCallbackUrl(request);
        OidcCallbackResult result = developerAuthService.handleOidcCallback(code, state, callbackUri);
        int maxAge = result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS;
        addAuthTokenCookie(response, result.getAccessToken(), maxAge);
        return org.springframework.http.ResponseEntity.status(302)
                .location(java.net.URI.create(result.getRedirectUrl()))
                .build();
    }

    private String buildCallbackUrl(HttpServletRequest request) {
        return UriComponentsBuilder.newInstance()
                .scheme(request.getScheme())
                .host(request.getServerName())
                .port(request.getServerPort() == 80 || request.getServerPort() == 443 ? -1 : request.getServerPort())
                .path(request.getContextPath() + "/api/developer/auth/sso/callback")
                .build()
                .toUriString();
    }

    /** 与 {@link com.funagent.controller.developer.WecomAuthController#buildCallbackUrl} 一致，支持反向代理头。 */
    private String buildFeishuCallbackUrl(HttpServletRequest request) {
        String scheme = request.getHeader("X-Forwarded-Proto");
        if (scheme == null || scheme.isEmpty()) {
            scheme = request.getScheme();
        }

        String host = request.getHeader("X-Forwarded-Host");
        if (host == null || host.isEmpty()) {
            host = request.getServerName();
        }

        boolean behindProxy = request.getHeader("X-Forwarded-Proto") != null;
        int port;
        String forwardedPort = request.getHeader("X-Forwarded-Port");
        if (forwardedPort != null && !forwardedPort.isEmpty()) {
            try {
                port = Integer.parseInt(forwardedPort);
            } catch (NumberFormatException ignored) {
                port = "https".equals(scheme) ? 443 : 80;
            }
        } else if (behindProxy) {
            port = "https".equals(scheme) ? 443 : 80;
        } else {
            port = request.getServerPort();
        }

        boolean defaultPort = ("http".equals(scheme) && port == 80)
                || ("https".equals(scheme) && port == 443);

        return UriComponentsBuilder.newInstance()
                .scheme(scheme)
                .host(host)
                .port(defaultPort ? -1 : port)
                .path(request.getContextPath() + "/api/developer/auth/feishu-sso/callback")
                .build()
                .toUriString();
    }

    @Operation(summary = "发送注册验证码", description = "向指定邮箱发送注册验证码，有效期内用于注册时校验")
    @PostMapping("/auth/send-register-code")
    public void sendRegisterCode(@RequestBody @Valid SendRegisterCodeParam param) {
        developerAuthService.sendRegisterCode(param);
    }

    @Operation(summary = "用户注册", description = "姓名、邮箱、密码、验证码；用户组可选，不传则使用默认用户组。校验失败返回验证码错误")
    @PostMapping("/register")
    public DeveloperRegisterResult register(@RequestBody @Valid DeveloperRegisterParam param) {
        return developerAuthService.register(param);
    }

    @Operation(
            summary = "当前用户详情",
            description =
                    "鉴权后返回当前登录开发者的 id、userName、email、avatarUrl、userGroupId、status、lastLoginAt、createdAt")
    @GetMapping("/account")
    @DeveloperAuth
    public DeveloperDetailResult getAccount(HttpServletRequest request) {
        return developerAuthService.getCurrentUserDetail(request);
    }

    @Operation(summary = "修改密码", description = "鉴权后入参仅新密码，直接更新当前开发者密码（不校验旧密码）")
    @PutMapping("/password")
    @DeveloperAuth
    public void updatePassword(
            HttpServletRequest request,
            @RequestBody @Valid UpdateDeveloperPasswordParam param) {
        developerAuthService.updatePassword(request, param.getNewPassword());
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    @DeveloperAuth
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        // Only clear developer session: revoke current developer token and clear developer auth cookie.
        // Do not clear or modify admin cookie (auth_token_admin) or other non-developer auth data.
        TokenUtil.revokeToken(request);
        clearAuthTokenCookie(response);
    }

    private void addAuthTokenCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        Cookie cookie = new Cookie(CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER, token);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds > 0 ? maxAgeSeconds : COOKIE_MAX_AGE_SECONDS);
        cookie.setSecure(false);
        response.addCookie(cookie);
    }

    private void clearAuthTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER, "");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }
}
