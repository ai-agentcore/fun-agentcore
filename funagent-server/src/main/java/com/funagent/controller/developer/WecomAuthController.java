package com.funagent.controller.developer;

import com.funagent.core.constant.CommonConstants;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.dto.result.developer.auth.OidcCallbackResult;
import com.funagent.dto.result.developer.auth.WecomAuthorizeUrlResult;
import com.funagent.service.DeveloperAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@Tag(name = "开发者-企业微信登录", description = "企业微信 OAuth2 授权登录")
@RestController
@RequestMapping("/developer/auth/wecom")
@RequiredArgsConstructor
@Validated
public class WecomAuthController {

    private static final int COOKIE_MAX_AGE_SECONDS = 7 * 24 * 3600;

    private final DeveloperAuthService developerAuthService;

    @Operation(summary = "获取企业微信授权 URL", description = "前端重定向用户到返回的 authorizationUrl，企业微信授权后会回调到 /developer/auth/wecom/callback")
    @GetMapping("/authorize")
    public WecomAuthorizeUrlResult getWecomAuthorizeUrl(HttpServletRequest request) {
        String callbackUrl = buildCallbackUrl(request);
        return developerAuthService.getWecomAuthorizeUrl(callbackUrl);
    }

    @Operation(summary = "企业微信授权回调", description = "企业微信携带 code 与 state 重定向到此 URL，后端用 code 换取用户信息、写入 Cookie 后重定向到前端")
    @GetMapping("/callback")
    public org.springframework.http.ResponseEntity<Void> wecomCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            HttpServletRequest request,
            HttpServletResponse response) {
        String callbackUri = buildCallbackUrl(request);
        OidcCallbackResult result = developerAuthService.handleWecomCallback(code, state, callbackUri);
        int maxAge = result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS;
        addAuthTokenCookie(response, result.getAccessToken(), maxAge);
        return org.springframework.http.ResponseEntity.status(302)
                .location(java.net.URI.create(result.getRedirectUrl()))
                .build();
    }

    @Operation(summary = "企业微信内嵌扫码登录", description = "前端通过 @wecom/jssdk 内嵌扫码面板拿到 code 后，调用此接口换取本系统 token")
    @PostMapping("/login")
    public AuthResult wecomCodeLogin(@RequestBody Map<String, String> body, HttpServletResponse response) {
        String code = body.get("code");
        AuthResult result = developerAuthService.handleWecomCodeLogin(code);
        int maxAge = result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS;
        addAuthTokenCookie(response, result.getAccessToken(), maxAge);
        return result;
    }

    private String buildCallbackUrl(HttpServletRequest request) {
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
                .path(request.getContextPath() + "/api/developer/auth/wecom/callback")
                .build()
                .toUriString();
    }

    private void addAuthTokenCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        Cookie cookie = new Cookie(CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER, token);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds > 0 ? maxAgeSeconds : COOKIE_MAX_AGE_SECONDS);
        cookie.setSecure(false);
        response.addCookie(cookie);
    }
}
