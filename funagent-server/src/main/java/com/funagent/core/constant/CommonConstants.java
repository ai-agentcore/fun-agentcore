package com.funagent.core.constant;

public class CommonConstants {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String USER_TYPE = "userType";
    public static final String USER_ID = "userId";
    /** 管理后台鉴权 Cookie，仅用于 /admin 页面及 /api/admins、/api/manage 等；与 user 端隔离，不可混用。 */
    public static final String AUTH_TOKEN_COOKIE_ADMIN = "auth_token_admin";
    /** 主应用（开发者端）鉴权 Cookie，仅用于 /user 页面及 /api/developer；与 admin 端隔离，不可混用。 */
    public static final String AUTH_TOKEN_COOKIE_DEVELOPER = "auth_token_developer";
    /** @deprecated Use {@link #AUTH_TOKEN_COOKIE_ADMIN} or {@link #AUTH_TOKEN_COOKIE_DEVELOPER} by path. */
    @Deprecated
    public static final String AUTH_TOKEN_COOKIE = "auth_token";
}
