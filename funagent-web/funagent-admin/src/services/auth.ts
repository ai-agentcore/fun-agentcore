import { apiUrl } from "../config/api";

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  admin: {
    id: number;
    username: string;
    displayName: string;
  };
}

export class AuthServiceError extends Error {
  code: "INVALID_CREDENTIALS" | "NETWORK_ERROR" | "EMPTY_RESPONSE";

  constructor(
    code: "INVALID_CREDENTIALS" | "NETWORK_ERROR" | "EMPTY_RESPONSE",
    message: string,
  ) {
    super(message);
    this.name = "AuthServiceError";
    this.code = code;
  }
}

interface LoginApiRaw {
  token?: unknown;
  accessToken?: unknown;
  access_token?: unknown;
  jwtToken?: unknown;
  admin?: unknown;
  user?: unknown;
  data?: unknown;
  message?: unknown;
  error?: unknown;
}

const MOCK_USERS: Array<{
  id: number;
  username: string;
  password: string;
  displayName: string;
}> = [
  {
    id: 1,
    username: "admin",
    password: "admin123",
    displayName: "系统管理员",
  },
  {
    id: 2,
    username: "demo",
    password: "demo123",
    displayName: "演示账号",
  },
];

const wait = (ms: number): Promise<void> =>
  new Promise((resolve) => {
    window.setTimeout(resolve, ms);
  });

const isMockMode = (): boolean =>
  typeof __MOCK_API__ !== "undefined" && __MOCK_API__;

const MOCK_SCENARIO_KEY = "mock_login_scenario";

const getMockScenario = (): "success" | "empty" | "error" => {
  const value = window.localStorage.getItem(MOCK_SCENARIO_KEY);
  if (value === "empty" || value === "error") {
    return value;
  }
  return "success";
};

const parseMessage = (raw: unknown): string | null => {
  if (!raw || typeof raw !== "object") {
    return null;
  }
  const candidate = raw as { message?: unknown; error?: unknown };
  if (typeof candidate.message === "string" && candidate.message.trim()) {
    return candidate.message;
  }
  if (typeof candidate.error === "string" && candidate.error.trim()) {
    return candidate.error;
  }
  return null;
};

const parseLoginResponse = (
  raw: unknown,
  fallbackUsername: string,
): LoginResponse => {
  const source = (raw ?? {}) as LoginApiRaw;
  const data =
    source.data && typeof source.data === "object"
      ? (source.data as LoginApiRaw)
      : null;

  const tokenCandidate =
    (typeof source.token === "string" && source.token) ||
    (typeof source.accessToken === "string" && source.accessToken) ||
    (typeof (source as { access_token?: unknown }).access_token === "string" &&
      (source as { access_token: string }).access_token) ||
    (typeof source.jwtToken === "string" && source.jwtToken) ||
    (data && typeof data.token === "string" && data.token) ||
    (data && typeof data.accessToken === "string" && data.accessToken) ||
    (data &&
      typeof (data as { access_token?: unknown }).access_token === "string" &&
      (data as { access_token: string }).access_token) ||
    (data && typeof data.jwtToken === "string" && data.jwtToken);

  if (!tokenCandidate) {
    throw new AuthServiceError(
      "NETWORK_ERROR",
      "登录响应格式不正确，请联系后端确认返回结构",
    );
  }

  const profileSource =
    (source.admin && typeof source.admin === "object" && source.admin) ||
    (source.user && typeof source.user === "object" && source.user) ||
    (data && data.admin && typeof data.admin === "object" && data.admin) ||
    (data && data.user && typeof data.user === "object" && data.user) ||
    {};

  const profile = profileSource as {
    id?: unknown;
    username?: unknown;
    displayName?: unknown;
    name?: unknown;
  };
  const id = typeof profile.id === "number" ? profile.id : 0;
  const username =
    (typeof profile.username === "string" && profile.username) ||
    fallbackUsername;
  const displayName =
    (typeof profile.displayName === "string" && profile.displayName) ||
    (typeof profile.name === "string" && profile.name) ||
    username;

  return {
    token: tokenCandidate,
    admin: {
      id,
      username,
      displayName,
    },
  };
};

const loginAdminWithMock = async (
  payload: LoginRequest,
): Promise<LoginResponse> => {
  await wait(700);

  const scenario = getMockScenario();
  if (scenario === "error") {
    throw new AuthServiceError("NETWORK_ERROR", "Mock 场景：网络异常，请重试");
  }
  if (scenario === "empty") {
    throw new AuthServiceError(
      "EMPTY_RESPONSE",
      "Mock 场景：登录响应为空，请重试",
    );
  }

  if (payload.username.toLowerCase() === "network") {
    throw new AuthServiceError("NETWORK_ERROR", "网络异常，请稍后重试");
  }

  const matched = MOCK_USERS.find(
    (item) =>
      item.username === payload.username && item.password === payload.password,
  );

  if (!matched) {
    throw new AuthServiceError("INVALID_CREDENTIALS", "用户名或密码错误");
  }

  return {
    token: `mock-token-${matched.id}`,
    admin: {
      id: matched.id,
      username: matched.username,
      displayName: matched.displayName,
    },
  };
};

const loginAdminWithRealApi = async (
  payload: LoginRequest,
): Promise<LoginResponse> => {
  let response: Response;
  try {
    response = await fetch(apiUrl("/admins/login"), {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
      credentials: "include",
    });
  } catch (_error) {
    throw new AuthServiceError("NETWORK_ERROR", "网络异常，请稍后重试");
  }

  let body: unknown = null;
  try {
    body = await response.json();
  } catch (_error) {
    body = null;
  }

  if (!response.ok) {
    const message = parseMessage(body);
    if (response.status === 401 || response.status === 403) {
      throw new AuthServiceError(
        "INVALID_CREDENTIALS",
        message ?? "用户名或密码错误",
      );
    }
    throw new AuthServiceError(
      "NETWORK_ERROR",
      message ?? "登录失败，请稍后重试",
    );
  }

  return parseLoginResponse(body, payload.username);
};

export const loginAdmin = async (
  payload: LoginRequest,
): Promise<LoginResponse> => {
  if (isMockMode()) {
    return loginAdminWithMock(payload);
  }
  return loginAdminWithRealApi(payload);
};

/**
 * 管理员登出：调用后端接口清除 Cookie 和 token，并清除本地 localStorage。
 */
export const logoutAdmin = async (): Promise<void> => {
  if (!isMockMode()) {
    try {
      await fetch(apiUrl("/admins/logout"), {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        credentials: "include",
      });
    } catch (_error) {
      // 忽略网络错误，继续清除本地数据
    }
  }
  // 清除本地存储
  localStorage.removeItem("admin_token");
  localStorage.removeItem("admin_profile");
};
