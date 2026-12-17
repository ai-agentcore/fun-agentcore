/**
 * 可配置的 API 后端地址，默认指向 http://localhost:8080
 * 通过环境变量 API_BASE_URL 覆盖（构建时注入）
 */
declare const __API_BASE_URL__: string;

const getBase = (): string => {
  const base =
    typeof __API_BASE_URL__ !== "undefined" && __API_BASE_URL__
      ? __API_BASE_URL__
      : "http://localhost:8080";
  return base.replace(/\/+$/, "");
};

let cached: string = "";

/** 获取 API 根地址（无末尾斜杠） */
export const getApiBaseUrl = (): string => {
  if (!cached) {
    cached = getBase();
  }
  return cached;
};

/** 将相对路径拼成完整 API URL */
export const apiUrl = (path: string): string => {
  const base = getApiBaseUrl();
  const p = path.startsWith("/") ? path : `/${path}`;
  return `${base}${p}`;
};

/** 401 未授权时跳转到登录页（HashRouter 使用 hash） */
const redirectToLogin = (): void => {
  localStorage.removeItem("admin_token");
  window.location.hash = "#/login";
};

/**
 * 封装 fetch：若 HTTP 状态为 401 则跳转登录页并抛错。
 * 供需要鉴权的 admin 接口使用，登录接口请继续使用原生 fetch。
 */
export const adminFetch = async (
  input: RequestInfo | URL,
  init?: RequestInit,
): Promise<Response> => {
  const response = await fetch(input, init);
  if (response.status === 401) {
    redirectToLogin();
    throw new Error("UNAUTHORIZED");
  }
  return response;
};

/**
 * 若响应体为 httpStatusCode=401 且 code="UNAUTHORIZED" 则跳转登录页并抛错。
 * 在 request 中拿到 body 后调用（如 await response.json() 之后）。
 */
export const redirectIfUnauthorized = (body: unknown): void => {
  if (body != null && typeof body === "object") {
    const obj = body as { httpStatusCode?: number; code?: string };
    if (
      obj.httpStatusCode === 401 &&
      (obj.code === "UNAUTHORIZED" || obj.code === "Unauthorized")
    ) {
      redirectToLogin();
      throw new Error("UNAUTHORIZED");
    }
  }
};
