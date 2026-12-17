package com.funagent.core.utils;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.signers.JWTSignerUtil;
import com.funagent.core.constant.CommonConstants;
import com.funagent.support.User;
import com.funagent.support.enums.UserType;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class TokenUtil {

    private static String JWT_SECRET;
    private static long JWT_EXPIRE_MILLIS;
    private static final Map<String, Long> INVALID_TOKENS = new ConcurrentHashMap<>();

    private static String getJwtSecret() {
        if (JWT_SECRET == null) {
            JWT_SECRET = SpringUtil.getProperty("jwt.secret");
        }
        if (StrUtil.isBlank(JWT_SECRET)) {
            throw new RuntimeException("JWT secret cannot be empty");
        }
        return JWT_SECRET;
    }

    private static long getJwtExpireMillis() {
        if (JWT_EXPIRE_MILLIS == 0) {
            String expiration = SpringUtil.getProperty("jwt.expiration");
            if (StrUtil.isBlank(expiration)) {
                throw new RuntimeException("JWT expiration is empty");
            }
            if (expiration.matches("\\d+[smhd]")) {
                JWT_EXPIRE_MILLIS = Duration.parse("PT" + expiration.toUpperCase()).toMillis();
            } else {
                JWT_EXPIRE_MILLIS = Long.parseLong(expiration);
            }
        }
        return JWT_EXPIRE_MILLIS;
    }

    public static String generateAdminToken(String userId) {
        return generateToken(UserType.ADMIN, userId);
    }

    public static String generateDeveloperToken(String userId) {
        return generateToken(UserType.DEVELOPER, userId);
    }

    private static String generateToken(UserType userType, String userId) {
        long now = System.currentTimeMillis();
        Map<String, String> claims =
                MapUtil.<String, String>builder()
                        .put(CommonConstants.USER_TYPE, userType.name())
                        .put(CommonConstants.USER_ID, userId)
                        .build();

        return JWT.create()
                .addPayloads(claims)
                .setIssuedAt(new Date(now))
                .setExpiresAt(new Date(now + getJwtExpireMillis()))
                .setSigner(JWTSignerUtil.hs256(getJwtSecret().getBytes(StandardCharsets.UTF_8)))
                .sign();
    }

    public static User parseUser(String token) {
        JWT jwt = JWTUtil.parseToken(token);
        boolean isValid =
                jwt.setSigner(JWTSignerUtil.hs256(getJwtSecret().getBytes(StandardCharsets.UTF_8)))
                        .verify();
        if (!isValid) {
            throw new IllegalArgumentException("Invalid token signature");
        }
        Object expObj = jwt.getPayloads().get(JWT.EXPIRES_AT);
        if (ObjectUtil.isNotNull(expObj)) {
            long expireAt = Long.parseLong(expObj.toString());
            if (expireAt * 1000 <= System.currentTimeMillis()) {
                throw new IllegalArgumentException("Token has expired");
            }
        }
        return jwt.getPayloads().toBean(User.class);
    }

    @SuppressWarnings("deprecation") // fallback to legacy auth_token for existing sessions
    public static String getTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader(CommonConstants.AUTHORIZATION_HEADER);
        String token = null;
        if (authHeader != null && authHeader.startsWith(CommonConstants.BEARER_PREFIX)) {
            token = authHeader.substring(CommonConstants.BEARER_PREFIX.length());
        }
        if (StrUtil.isBlank(token)) {
            String cookieName = resolveAuthCookieName(request.getRequestURI());
            if (cookieName != null) {
                token =
                        Optional.ofNullable(request.getCookies())
                                .flatMap(
                                        cookies ->
                                                Arrays.stream(cookies)
                                                        .filter(c -> cookieName.equals(c.getName()))
                                                        .map(Cookie::getValue)
                                                        .findFirst())
                                .orElse(null);
            }
            if (StrUtil.isBlank(token)) {
                token =
                        Optional.ofNullable(request.getCookies())
                                .flatMap(
                                        cookies ->
                                                Arrays.stream(cookies)
                                                        .filter(
                                                                cookie ->
                                                                        CommonConstants.AUTH_TOKEN_COOKIE
                                                                                .equals(cookie.getName()))
                                                        .map(Cookie::getValue)
                                                        .findFirst())
                                .orElse(null);
            }
        }
        if (StrUtil.isBlank(token) || isTokenRevoked(token)) {
            return null;
        }
        return token;
    }

    /**
     * Resolve which auth cookie to use by request path so admin and developer tokens do not override each other.
     * @return cookie name for the path, or null to fall back to legacy auth_token
     */
    /**
     * 按请求路径选择使用的 Cookie，admin 与 user 页面及对应 API 使用不同 cookie，互不混用。
     * - /admin、/api/admins、/api/manage 等 -> auth_token_admin
     * - /user、/api/developer -> auth_token_developer
     */
    private static String resolveAuthCookieName(String requestUri) {
        if (requestUri == null) {
            return null;
        }
        if (requestUri.startsWith("/admin")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_ADMIN;
        }
        if (requestUri.startsWith("/user")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER;
        }
        if (requestUri.startsWith("/api/manage") || requestUri.startsWith("/api/system")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_ADMIN;
        }
        if (requestUri.startsWith("/api/user-groups") || requestUri.startsWith("/api/auth-config")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_ADMIN;
        }
        if (requestUri.startsWith("/api/admins") && !requestUri.contains("/login") && !requestUri.contains("/init") && !requestUri.contains("/need-init")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_ADMIN;
        }
        if (requestUri.startsWith("/api/developer")) {
            return CommonConstants.AUTH_TOKEN_COOKIE_DEVELOPER;
        }
        return null;
    }

    public static void revokeToken(String token) {
        if (StrUtil.isBlank(token)) {
            return;
        }
        long expireAt = getTokenExpireTime(token);
        INVALID_TOKENS.put(token, expireAt);
        cleanExpiredTokens();
    }

    private static long getTokenExpireTime(String token) {
        JWT jwt = JWTUtil.parseToken(token);
        Object expObj = jwt.getPayloads().get(JWT.EXPIRES_AT);
        if (ObjectUtil.isNotNull(expObj)) {
            return Long.parseLong(expObj.toString()) * 1000;
        }
        return System.currentTimeMillis() + getJwtExpireMillis();
    }

    public static void revokeToken(HttpServletRequest request) {
        String token = getTokenFromRequest(request);
        if (StrUtil.isNotBlank(token)) {
            revokeToken(token);
        }
    }

    public static boolean isTokenRevoked(String token) {
        if (StrUtil.isBlank(token)) {
            return false;
        }
        Long expireAt = INVALID_TOKENS.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt <= System.currentTimeMillis()) {
            INVALID_TOKENS.remove(token);
            return false;
        }
        return true;
    }

    private static void cleanExpiredTokens() {
        long now = System.currentTimeMillis();
        INVALID_TOKENS.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    public static long getTokenExpiresIn() {
        return getJwtExpireMillis() / 1000;
    }
}
