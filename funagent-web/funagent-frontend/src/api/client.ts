import {
  clearDeveloperLoginToken,
  getDeveloperBearerTokenIfPresent,
} from "../config/developerSession";
import { getServerErrorBody } from "../utils/errorMessage";

/** API 请求失败时抛出，携带服务端返回的 code/requestId 供错误弹窗展示 */
export class ApiError extends Error {
  details?: { code?: string; requestId?: string };
  /** 为 true 时不走各页面 catch 里的 showError（已由全局鉴权失效流程处理） */
  skipGlobalErrorModal?: boolean;

  constructor(
    message: string,
    details?: { code?: string; requestId?: string },
    options?: { skipGlobalErrorModal?: boolean },
  ) {
    super(message);
    this.name = "ApiError";
    this.details = details;
    this.skipGlobalErrorModal = options?.skipGlobalErrorModal;
  }
}

/** 与 funagent-admin config/api.ts：清 token + Hash 进登录页 */
function redirectToLogin(): void {
  clearDeveloperLoginToken();
  window.location.hash = "#/login";
}

function isUnauthorizedErrorBody(
  code: string | undefined,
  httpStatusCode: string | undefined,
  resStatus: number,
): boolean {
  const unauthorizedCode = code === "UNAUTHORIZED" || code === "Unauthorized";
  if (!unauthorizedCode) return false;
  const body401 = httpStatusCode === "401" || Number(httpStatusCode) === 401;
  return body401 || resStatus === 401;
}

function handleUnauthorizedFromApi(): void {
  redirectToLogin();
}

function developerAuthHeaders(): Record<string, string> {
  const token = getDeveloperBearerTokenIfPresent();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

async function handleResponseAsJson<T>(res: Response): Promise<T> {
  if (!res.ok) {
    const text = await res.text();
    let bodyUnknown: unknown = null;
    try {
      bodyUnknown = text ? JSON.parse(text) : null;
    } catch {
      // leave bodyUnknown null
    }
    const errBody = getServerErrorBody(
      bodyUnknown,
      text || `HTTP ${res.status}`,
    );
    if (
      isUnauthorizedErrorBody(errBody.code, errBody.httpStatusCode, res.status)
    ) {
      handleUnauthorizedFromApi();
      throw new ApiError(
        errBody.message,
        { code: errBody.code, requestId: errBody.requestId },
        { skipGlobalErrorModal: true },
      );
    }
    throw new ApiError(errBody.message, {
      code: errBody.code,
      requestId: errBody.requestId,
    });
  }
  const contentType = res.headers.get("content-type");
  if (contentType && contentType.includes("application/json")) {
    const data = (await res.json()) as T & {
      code?: unknown;
      httpStatusCode?: unknown;
      successResponse?: unknown;
      message?: unknown;
      requestId?: unknown;
    };
    if (data != null && typeof data === "object") {
      const errBody = getServerErrorBody(data, "请求失败");
      if (
        isUnauthorizedErrorBody(
          errBody.code,
          errBody.httpStatusCode,
          res.status,
        )
      ) {
        handleUnauthorizedFromApi();
        throw new ApiError(
          errBody.message,
          { code: errBody.code, requestId: errBody.requestId },
          { skipGlobalErrorModal: true },
        );
      }
    }
    return data as T;
  }
  return undefined as unknown as T;
}

/**
 * 基础请求：未 mock 时请求真实 API。
 * 失败时抛出 ApiError（含 message 与可选的 code/requestId），便于 ErrorModal 展示。
 */
export async function request<T>(
  path: string,
  options: Omit<RequestInit, "body"> & { method?: string; body?: unknown } = {},
): Promise<T> {
  const { method = "GET", body, ...rest } = options;
  const url = `${__API_BASE_URL__}${path}`;
  const res = await fetch(url, {
    method,
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      ...developerAuthHeaders(),
      ...(rest.headers as Record<string, string>),
    },
    ...(body !== undefined && { body: JSON.stringify(body) }),
    ...rest,
  });
  return handleResponseAsJson<T>(res);
}

/** POST multipart/form-data（不设 Content-Type，由浏览器写入 boundary） */
export async function postFormData<T>(
  path: string,
  formData: FormData,
  options: Pick<RequestInit, "signal"> = {},
): Promise<T> {
  const url = `${__API_BASE_URL__}${path}`;
  const res = await fetch(url, {
    method: "POST",
    credentials: "include",
    headers: developerAuthHeaders(),
    body: formData,
    signal: options.signal,
  });
  return handleResponseAsJson<T>(res);
}
