import { clearDeveloperLoginToken } from "../config/developerSession";
import { request } from "./client";
import type {
  ApiResponse,
  LoginSuccessData,
  AuthResult,
  OidcAuthorizeUrlResult,
  DeveloperDetailResult,
  DeveloperRegisterResult,
  DeveloperLoginParam,
  DeveloperSsoLoginParam,
  SendRegisterCodeParam,
  DeveloperRegisterParam,
  UpdateDeveloperPasswordParam,
} from "./types";
/** 邮箱+密码登录；成功时后端返回 code 为 "200"，data 为 { message: "login success" }，前端通过 code 判断是否成功 */
export async function loginByEmail(
  body: DeveloperLoginParam,
): Promise<ApiResponse<LoginSuccessData>> {
  return request<ApiResponse<LoginSuccessData>>("/developer/login", { method: "POST", body });
}

/**
 * OIDC 授权码流：获取 IdP 授权 URL。前端将用户重定向到返回的 data.authorizationUrl，
 * IdP 登录后会回调后端 /developer/auth/sso/callback，后端再重定向到配置的 redirect_uri 并带上 access_token（hash 片段）。
 * 响应格式：{ code, data: { authorizationUrl, state }, ... }
 */
export async function getOidcAuthorizeUrl(): Promise<
  ApiResponse<OidcAuthorizeUrlResult>
> {
  return request<ApiResponse<OidcAuthorizeUrlResult>>(
    "/developer/auth/sso/authorize",
    { method: "GET" },
  );
}

/** 企业微信登录配置信息（含 JSSDK 内嵌扫码所需参数） */
export interface WecomConfigResult {
  authorizationUrl: string | null;
  state: string | null;
  enabled: boolean;
  corpId: string | null;
  agentId: string | null;
  redirectUri: string | null;
}

/**
 * 获取企业微信登录配置（corpId、agentId、redirectUri 等），
 * 前端用于初始化 @wecom/jssdk 内嵌扫码面板。
 */
export async function getWecomAuthorizeUrl(): Promise<
  ApiResponse<WecomConfigResult>
> {
  return request<ApiResponse<WecomConfigResult>>(
    "/developer/auth/wecom/authorize",
    { method: "GET" },
  );
}

/** 飞书 QR SDK：authorize 所需参数 */
export interface FeishuAuthorizeUrlResult {
  enabled: boolean;
  clientId: string | null;
  redirectUri: string | null;
  state: string | null;
}

/** GET /developer/auth/feishu/authorize */
export async function getFeishuAuthorizeUrl(): Promise<
  ApiResponse<FeishuAuthorizeUrlResult>
> {
  return request<ApiResponse<FeishuAuthorizeUrlResult>>(
    "/developer/auth/feishu/authorize",
    { method: "GET" },
  );
}

/** 钉钉 DTFrameLogin：authorize 所需参数 */
export interface DingtalkAuthorizeUrlResult {
  enabled: boolean;
  clientId: string | null;
  redirectUri: string | null;
  state: string | null;
}

/** GET /developer/auth/dingtalk/authorize */
export async function getDingtalkAuthorizeUrl(): Promise<
  ApiResponse<DingtalkAuthorizeUrlResult>
> {
  return request<ApiResponse<DingtalkAuthorizeUrlResult>>(
    "/developer/auth/dingtalk/authorize",
    { method: "GET" },
  );
}

/**
 * 企业微信内嵌扫码登录：前端通过 JSSDK 拿到 code 后调用此接口换取本系统 token。
 */
export async function wecomCodeLogin(code: string): Promise<ApiResponse<{ access_token: string; expires_in: number }>> {
  return request<ApiResponse<{ access_token: string; expires_in: number }>>(
    "/developer/auth/wecom/login",
    { method: "POST", body: { code } },
  );
}

/** SSO 登录（前端已拿到 id_token 时调用，如 SPA 内嵌 IdP SDK 拿到 token 后调此接口） */
export async function loginBySso(
  body: DeveloperSsoLoginParam,
): Promise<AuthResult> {
  return request<AuthResult>("/developer/login/sso", { method: "POST", body });
}

/** 发送注册验证码 */
export async function sendRegisterCode(
  body: SendRegisterCodeParam,
): Promise<void> {
  return request<void>("/developer/auth/send-register-code", {
    method: "POST",
    body,
  });
}

/** 用户注册 */
export async function register(
  body: DeveloperRegisterParam,
): Promise<DeveloperRegisterResult> {
  return request<DeveloperRegisterResult>("/developer/register", {
    method: "POST",
    body,
  });
}

/**
 * 当前用户详情（GET /developer/account）。鉴权失败时请求会抛错（如 401），调用方需 catch 并清空状态或跳转登录。
 */
export async function getDeveloperAccount(): Promise<
  ApiResponse<DeveloperDetailResult>
> {
  return request<ApiResponse<DeveloperDetailResult>>("/developer/account", {
    method: "GET",
  });
}

/**
 * 修改当前用户密码（PUT /developer/password）。入参仅 newPassword，鉴权通过 Cookie。失败时抛错，调用方需 catch。
 */
export async function updateDeveloperPassword(
  body: UpdateDeveloperPasswordParam,
): Promise<void> {
  return request<void>("/developer/password", {
    method: "PUT",
    body,
  });
}

/**
 * 登出：调用后端清除 Cookie，并清除前端 localStorage 中的 token（与 admin 登出方式一致）。
 * 前端若有登出按钮或路由守卫，应调用此方法。
 */
export async function logout(): Promise<void> {
  await request<void>("/developer/logout", { method: "POST" });
  clearDeveloperLoginToken();
}
