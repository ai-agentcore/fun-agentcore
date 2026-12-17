import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorBody } from "../utils/errorMessage";

export interface UserGroupItem {
  id: string;
  name: string;
  description: string;
  isDefault?: boolean;
  userCount: number;
  createdAt: string;
}

export interface UserItem {
  id: string;
  name: string;
  email: string;
  status: "active" | "disabled";
  group: string;
  userGroupId?: string;
  lastLogin: string;
  createdAt: string;
}

export interface UserGroupFormPayload {
  name: string;
  description: string;
  isDefault?: boolean;
}

export interface UserFormPayload {
  name: string;
  email: string;
  group: string;
  initialPassword?: string;
}

export class PermissionServiceError extends Error {
  details?: { code?: string; requestId?: string };

  constructor(message: string, details?: { code?: string; requestId?: string }) {
    super(message);
    this.name = "PermissionServiceError";
    this.details = details;
  }
}

export const isMockMode = (): boolean => false;

export const request = async <T>(path: string, init?: RequestInit): Promise<T> => {
  let response: Response;
  try {
    response = await adminFetch(apiUrl(path), {
      ...init,
      credentials: "include",
    });
  } catch (error) {
    if (error instanceof Error && error.message === "UNAUTHORIZED") throw error;
    throw new PermissionServiceError("网络异常，请稍后重试");
  }
  const body = await response.json().catch(() => null);
  redirectIfUnauthorized(body);
  if (!response.ok) {
    const error = getServerErrorBody(body, "请求失败，请重试");
    throw new PermissionServiceError(error.message, {
      code: error.code,
      requestId: error.requestId,
    });
  }
  return body as T;
};

export const unwrapData = <T>(raw: unknown): T => {
  if (raw && typeof raw === "object" && "data" in raw) {
    return (raw as { data: T }).data;
  }
  return raw as T;
};

export * from "./usergroup";
export * from "./user";
