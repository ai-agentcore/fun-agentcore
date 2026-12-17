import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorMessage } from "../utils/errorMessage";

export interface DatabaseConfig {
  host: string;
  port: number;
  databaseName: string;
  username: string;
  passwordConfigured: boolean;
}

export interface EmailConfig {
  smtpServer: string;
  smtpPort: string;
  senderEmail: string;
  senderName: string;
  emailAccount: string;
  passwordMasked: string;
  encryption: string;
}

export interface AliyunConfig {
  accessKeyId: string;
  accessKeySecretMasked: string;
  aliyunUid: string | null;
}

export interface UpdateAdminPasswordPayload {
  password: string;
}

export interface UpdateEmailConfigPayload {
  smtpServer: string;
  smtpPort: string;
  senderEmail: string;
  senderName: string;
  emailAccount: string;
  password?: string;
  encryption: string;
}

export interface UpdateAliyunConfigPayload {
  accessKeyId: string;
  accessKeySecret: string;
  stsToken?: string;
}

export interface SsoConfig {
  useSso: boolean;
  ssoProtocolType: string;
  clientId: string;
  clientSecret: string;
  authorizationUri: string;
  tokenUri: string;
  scope: string;
  issuerUri: string;
  redirectUri: string;
}

export interface WecomConfig {
  wecomEnabled: boolean;
  wecomCorpId: string;
  wecomAgentId: string;
  wecomSecret: string;
  redirectUri: string;
  trustedDomainVerifyFile?: string;
}

export interface FeishuConfig {
  feishuEnabled: boolean;
  feishuAppId: string;
  feishuAppSecret: string;
  redirectUri: string;
}

export interface DingtalkConfig {
  dingtalkEnabled: boolean;
  dingtalkAppId: string;
  dingtalkAppSecret: string;
  redirectUri: string;
}

export interface AdminInfo {
  lastLoginTime?: string;
  adminId: string;
  username: string;
}

export class SettingsServiceError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "SettingsServiceError";
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await adminFetch(apiUrl(path), {
      ...init,
      credentials: "include",
    });
  } catch (error) {
    if (error instanceof Error && error.message === "UNAUTHORIZED") throw error;
    throw new SettingsServiceError("网络异常，请稍后重试");
  }
  const body = await response.json().catch(() => null);
  redirectIfUnauthorized(body);
  if (!response.ok) {
    throw new SettingsServiceError(
      getServerErrorMessage(body, "请求失败，请重试"),
    );
  }
  if (body && typeof body === "object" && "data" in body) {
    return (body as { data: T }).data;
  }
  return body as T;
}

const json = (method: string, body: unknown): RequestInit => ({
  method,
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify(body),
});

export async function fetchAdminInfo(): Promise<AdminInfo> {
  return request<AdminInfo>("/admins");
}

export async function updateAdminPassword(
  payload: UpdateAdminPasswordPayload,
): Promise<void> {
  await request<void>(
    "/admins/password",
    json("PATCH", { newPassword: payload.password }),
  );
}

export async function fetchDatabaseConfig(): Promise<DatabaseConfig> {
  return request<DatabaseConfig>("/system/settings/database");
}

export async function fetchEmailConfig(): Promise<EmailConfig> {
  const result = await request<{
    smtpHost?: string;
    smtpPort?: number;
    fromEmail?: string;
    fromName?: string;
    username?: string;
    passwordConfigured?: boolean;
    encryption?: string;
  }>("/system/settings/email");
  return {
    smtpServer: result.smtpHost ?? "",
    smtpPort: result.smtpPort == null ? "" : String(result.smtpPort),
    senderEmail: result.fromEmail ?? "",
    senderName: result.fromName ?? "",
    emailAccount: result.username ?? "",
    passwordMasked: result.passwordConfigured ? "******" : "",
    encryption: result.encryption ?? "NONE",
  };
}

export async function updateEmailConfig(
  payload: UpdateEmailConfigPayload,
): Promise<EmailConfig> {
  await request(
    "/system/settings/email",
    json("PUT", {
      smtpHost: payload.smtpServer,
      smtpPort: Number(payload.smtpPort),
      fromEmail: payload.senderEmail,
      fromName: payload.senderName,
      username: payload.emailAccount,
      password: payload.password || undefined,
      encryption: payload.encryption,
    }),
  );
  return fetchEmailConfig();
}

export async function sendTestEmail(to?: string): Promise<void> {
  const query = to ? `?${new URLSearchParams({ to })}` : "";
  await request<void>(`/system/settings/email/test${query}`, {
    method: "POST",
  });
}

export async function fetchCredentials(): Promise<AliyunConfig> {
  const result = await request<{
    accessKey?: string;
    accessSecret?: string;
    aliyunUid?: string;
  }>("/system/settings/credentials");
  return {
    accessKeyId: result.accessKey ?? "",
    accessKeySecretMasked: result.accessSecret ?? "",
    aliyunUid: result.aliyunUid ?? null,
  };
}

export async function updateAliyunConfig(
  payload: UpdateAliyunConfigPayload,
): Promise<void> {
  await request<void>(
    "/system/settings/credentials",
    json("PUT", {
      accessKey: payload.accessKeyId,
      accessSecret: payload.accessKeySecret,
      stsToken: payload.stsToken,
    }),
  );
}

export async function fetchAllowUserRegistration(): Promise<boolean> {
  const result = await request<{ allowUserRegistration?: boolean }>(
    "/system/settings/auth/registration",
  );
  return result.allowUserRegistration !== false;
}

export async function updateAllowUserRegistration(
  value: boolean,
): Promise<boolean> {
  const result = await request<{ allowUserRegistration?: boolean }>(
    "/system/settings/auth/registration",
    json("PUT", { allowUserRegistration: value }),
  );
  return result.allowUserRegistration !== false;
}

const emptySso: SsoConfig = {
  useSso: false,
  ssoProtocolType: "OIDC",
  clientId: "",
  clientSecret: "",
  authorizationUri: "",
  tokenUri: "",
  scope: "openid email",
  issuerUri: "",
  redirectUri: "",
};

export async function fetchSsoConfig(): Promise<SsoConfig> {
  return {
    ...emptySso,
    ...(await request<Partial<SsoConfig>>("/system/settings/auth/sso")),
  };
}

export function updateSsoConfig(payload: SsoConfig): Promise<SsoConfig> {
  return request<SsoConfig>("/system/settings/auth/sso", json("PUT", payload));
}

export async function fetchWecomConfig(): Promise<WecomConfig> {
  return {
    wecomEnabled: false,
    wecomCorpId: "",
    wecomAgentId: "",
    wecomSecret: "",
    redirectUri: "",
    ...(await request<Partial<WecomConfig>>("/auth-config/wecom")),
  };
}

export function updateWecomConfig(payload: WecomConfig): Promise<WecomConfig> {
  return request<WecomConfig>("/auth-config/wecom", json("PUT", payload));
}

export async function uploadWecomTrustedDomainVerifyFile(
  file: File,
): Promise<string> {
  const form = new FormData();
  form.append("file", file);
  const result = await request<{ fileName?: string }>(
    "/auth-config/wecom/trusted-domain-verify",
    { method: "POST", body: form },
  );
  return result.fileName ?? "";
}

export async function fetchFeishuConfig(): Promise<FeishuConfig> {
  return {
    feishuEnabled: false,
    feishuAppId: "",
    feishuAppSecret: "",
    redirectUri: "",
    ...(await request<Partial<FeishuConfig>>("/auth-config/feishu")),
  };
}

export function updateFeishuConfig(
  payload: FeishuConfig,
): Promise<FeishuConfig> {
  return request<FeishuConfig>("/auth-config/feishu", json("PUT", payload));
}

export async function fetchDingtalkConfig(): Promise<DingtalkConfig> {
  return {
    dingtalkEnabled: false,
    dingtalkAppId: "",
    dingtalkAppSecret: "",
    redirectUri: "",
    ...(await request<Partial<DingtalkConfig>>("/auth-config/dingtalk")),
  };
}

export function updateDingtalkConfig(
  payload: DingtalkConfig,
): Promise<DingtalkConfig> {
  return request<DingtalkConfig>("/auth-config/dingtalk", json("PUT", payload));
}
