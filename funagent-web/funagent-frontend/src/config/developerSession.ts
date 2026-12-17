/**
 * 与 funagent-admin 的 admin_token  gate 对齐：用 localStorage 判断「已登录」再进壳子。
 * 开发者邮箱登录仅写 HttpOnly Cookie，成功时前端写入占位值表示会话存在（与 admin 存 token 同理）。
 */
export const DEVELOPER_TOKEN_KEY = "funagent_access_token";

/** SSO 回调等场景会写入真实 token；邮箱登录成功写占位，仅用于路由守卫 */
export const DEVELOPER_COOKIE_SESSION_MARKER = "cookie";

export function hasDeveloperLoginToken(): boolean {
  return Boolean(localStorage.getItem(DEVELOPER_TOKEN_KEY));
}

export function clearDeveloperLoginToken(): void {
  localStorage.removeItem(DEVELOPER_TOKEN_KEY);
}

/**
 * 若 localStorage 中为真实 JWT（如 SSO hash 写入），返回该串供 Authorization 使用。
 * 邮箱登录仅写占位 "cookie"，鉴权依赖 HttpOnly Cookie，此处返回 null。
 */
export function getDeveloperBearerTokenIfPresent(): string | null {
  const raw = localStorage.getItem(DEVELOPER_TOKEN_KEY);
  if (
    !raw ||
    raw === DEVELOPER_COOKIE_SESSION_MARKER ||
    raw === "mock-after-register"
  ) {
    return null;
  }
  const parts = raw.split(".");
  if (parts.length < 3) {
    return null;
  }
  return raw;
}
