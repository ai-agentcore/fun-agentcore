import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorBody } from "../utils/errorMessage";

export interface ApiKeyItem {
  id: string;
  name: string;
  prefix: string;
  apiKey?: string;
  status: number;
  lastUsedAt: string | null;
  expiresAt: string | null;
  createdAt: string;
}

export interface CreateApiKeyPayload {
  name: string;
  expireDays?: number;
}

export interface UpdateApiKeyPayload {
  name?: string;
  status?: number;
}

export class ApiKeyServiceError extends Error {
  details?: { code?: string; requestId?: string };
  constructor(
    message: string,
    details?: { code?: string; requestId?: string },
  ) {
    super(message);
    this.name = "ApiKeyServiceError";
    this.details = details;
  }
}

const request = async <T>(path: string, init?: RequestInit): Promise<T> => {
  let response: Response;
  try {
    response = await adminFetch(apiUrl(path), {
      ...init,
      credentials: "include",
    });
  } catch (_e) {
    throw new ApiKeyServiceError("网络异常，请稍后重试");
  }
  let body: unknown = null;
  try {
    body = await response.json();
  } catch (_e) {
    body = null;
  }
  redirectIfUnauthorized(body);
  if (!response.ok) {
    const errBody = getServerErrorBody(body, "请求失败，请重试");
    throw new ApiKeyServiceError(errBody.message, {
      code: errBody.code,
      requestId: errBody.requestId,
    });
  }
  return body as T;
};

const unwrapData = <T>(raw: unknown): T => {
  if (raw && typeof raw === "object" && "data" in raw) {
    return (raw as { data: T }).data;
  }
  return raw as T;
};

export const listApiKeys = async (): Promise<ApiKeyItem[]> => {
  const raw = await request<unknown>("/admins/api-keys");
  return unwrapData<ApiKeyItem[]>(raw);
};

export const createApiKey = async (
  payload: CreateApiKeyPayload,
): Promise<ApiKeyItem> => {
  const raw = await request<unknown>("/admins/api-keys", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return unwrapData<ApiKeyItem>(raw);
};

export const updateApiKey = async (
  keyId: string,
  payload: UpdateApiKeyPayload,
): Promise<ApiKeyItem> => {
  const raw = await request<unknown>(`/admins/api-keys/${keyId}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return unwrapData<ApiKeyItem>(raw);
};

export const deleteApiKey = async (keyId: string): Promise<void> => {
  await request<unknown>(`/admins/api-keys/${keyId}`, {
    method: "DELETE",
  });
};
