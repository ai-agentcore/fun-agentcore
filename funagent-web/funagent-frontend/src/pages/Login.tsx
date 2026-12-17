import React, { useState, useEffect, useCallback, useRef } from "react";
import { useNavigate } from "react-router-dom";
import { Shield, Mail, Lock, User, ArrowRight, ArrowLeft } from "lucide-react";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import {
  loginByEmail,
  getOidcAuthorizeUrl,
  getWecomAuthorizeUrl,
  getFeishuAuthorizeUrl,
  getDingtalkAuthorizeUrl,
  wecomCodeLogin,
  sendRegisterCode,
  register,
} from "../api/auth";
import type {
  WecomConfigResult,
  FeishuAuthorizeUrlResult,
  DingtalkAuthorizeUrlResult,
} from "../api/auth";
import {
  DEVELOPER_COOKIE_SESSION_MARKER,
  DEVELOPER_TOKEN_KEY,
} from "../config/developerSession";

const FEISHU_QR_SDK_URL =
  "https://lf-package-cn.feishucdn.com/obj/feishu-static/lark/passport/qrcode/LarkSSOSDKWebQRCode-1.0.3.js";

const DINGTALK_DDLOGIN_URL =
  "https://g.alicdn.com/dingding/h5-dingtalk-login/0.21.0/ddlogin.js";

type FeishuQrLoginHandle = {
  matchOrigin: (origin: string) => boolean;
  matchData: (data: unknown) => boolean;
};

type DingtalkLoginResult = {
  redirectUrl?: string;
  authCode?: string;
  state?: string;
};

/** 钉钉 passport 部分版本 success 回调会返回整段 JSON，而非仅含 redirectUrl */
type DingtalkPassportQrEnvelope = {
  success?: boolean;
  message?: string;
  result?: {
    pass?: boolean;
    url?: string;
  };
};

/**
 * 从 DTFrameLogin 成功回调入参中解析应 **整页跳转** 的后端 OAuth callback URL。
 *
 * **标准登录链路（本产品）：**
 * - 浏览器 **`GET`** `.../api/developer/auth/dingtalk-sso/callback?code=...&state=...`，由 **后端** 用 `code` 换用户访问令牌、拉用户信息、建会话、`Set-Cookie`，再 **302** 回前端。
 * - **禁止**在浏览器里再用 `code` / `authCode` 去调钉钉 OpenAPI 做「换票 / 拉用户信息」——避免泄露 client_secret，也与现有后端 callback 一致。
 *
 * 成功回调常见两种形态：
 * - `{ redirectUrl }`（钉钉文档示例）
 * - `{ success: true, result: { url, pass, ... } }`（与钉钉 passport 返回 JSON 形一致，由 SDK 传入回调，非本页自行 `fetch`）
 */
function resolveDingtalkCallbackNavigateUrl(loginResult: unknown): string | null {
  // Some DingTalk SDK builds pass a JSON string instead of an object.
  // We normalize here so downstream logic can rely on object-shape checks.
  let normalized: unknown = loginResult;
  if (typeof normalized === "string") {
    const raw = normalized.trim();
    if (raw) {
      try {
        normalized = JSON.parse(raw) as unknown;
      } catch {
        // ignore parse errors; fall through to null
      }
    }
  }

  if (normalized == null || typeof normalized !== "object") return null;
  const r = normalized as DingtalkLoginResult & DingtalkPassportQrEnvelope;

  if (typeof r.redirectUrl === "string" && r.redirectUrl.trim()) {
    return r.redirectUrl.trim();
  }

  const env = normalized as DingtalkPassportQrEnvelope;
  if (env.success === true && env.result && typeof env.result === "object") {
    const url = env.result.url;
    if (typeof url === "string" && url.trim()) return url.trim();
  }
  if (env.result && typeof env.result.url === "string" && env.result.url.trim()) {
    return env.result.url.trim();
  }
  return null;
}

function forceFullPageNavigate(rawUrl: string) {
  // Some callback payloads might come as raw JSON-ish strings containing escaped slashes.
  // Normal URLs never contain backslashes, so this is safe and makes navigation resilient.
  const url = rawUrl.replace(/\\\//g, "/").trim();
  if (!url) return;

  // Prefer top-level navigation in case DingTalk login runs in an iframe-ish context.
  try {
    const topWindow = window.top ?? window;
    topWindow.location.assign(url);
    return;
  } catch {
    // ignore
  }

  // Fallbacks
  try {
    window.location.assign(url);
    return;
  } catch {
    // ignore
  }
  try {
    window.open(url, "_self");
  } catch {
    // ignore
  }
}

function appendQueryParam(url: string, key: string, value: string): string {
  try {
    const u = new URL(url);
    u.searchParams.set(key, value);
    return u.toString();
  } catch {
    const sep = url.includes("?") ? "&" : "?";
    return `${url}${sep}${encodeURIComponent(key)}=${encodeURIComponent(value)}`;
  }
}

declare global {
  interface Window {
    QRLogin?: (opts: Record<string, string>) => FeishuQrLoginHandle;
    DTFrameLogin?: (
      layout: { id: string; width: number; height: number },
      auth: Record<string, string>,
      onSuccess: (r: DingtalkLoginResult | DingtalkPassportQrEnvelope) => void,
      onError: (msg: string) => void,
    ) => void;
  }
}

function loadFeishuQrSdk(): Promise<void> {
  return new Promise((resolve, reject) => {
    if (typeof window.QRLogin === "function") {
      resolve();
      return;
    }
    const existing = document.querySelector(
      `script[src="${FEISHU_QR_SDK_URL}"]`,
    ) as HTMLScriptElement | null;
    if (existing) {
      if (typeof window.QRLogin === "function") {
        resolve();
        return;
      }
      existing.addEventListener("load", () => resolve(), { once: true });
      existing.addEventListener(
        "error",
        () => reject(new Error("飞书 SDK 加载失败")),
        { once: true },
      );
      return;
    }
    const s = document.createElement("script");
    s.src = FEISHU_QR_SDK_URL;
    s.async = true;
    s.onload = () => resolve();
    s.onerror = () => reject(new Error("飞书 SDK 加载失败"));
    document.body.appendChild(s);
  });
}

function loadDingtalkDdloginScript(): Promise<void> {
  return new Promise((resolve, reject) => {
    if (typeof window.DTFrameLogin === "function") {
      resolve();
      return;
    }
    const existing = document.querySelector(
      `script[src="${DINGTALK_DDLOGIN_URL}"]`,
    ) as HTMLScriptElement | null;
    if (existing) {
      if (typeof window.DTFrameLogin === "function") {
        resolve();
        return;
      }
      existing.addEventListener("load", () => resolve(), { once: true });
      existing.addEventListener(
        "error",
        () => reject(new Error("钉钉登录脚本加载失败")),
        { once: true },
      );
      return;
    }
    const s = document.createElement("script");
    s.src = DINGTALK_DDLOGIN_URL;
    s.async = true;
    s.onload = () => resolve();
    s.onerror = () => reject(new Error("钉钉登录脚本加载失败"));
    document.body.appendChild(s);
  });
}

export const Login: React.FC = () => {
  const navigate = useNavigate();
  const [showAccountLogin, setShowAccountLogin] = useState(true);
  const [isLogin, setIsLogin] = useState(true);
  const [formData, setFormData] = useState({
    email: "",
    password: "",
    name: "",
    confirmPassword: "",
    verificationCode: "",
  });
  const [codeSent, setCodeSent] = useState(false);
  const [countdown, setCountdown] = useState(0);

  const [loginLoading, setLoginLoading] = useState(false);
  const [ssoLoading, setSsoLoading] = useState(false);
  const [wecomLoading, setWecomLoading] = useState(false);
  const [showWecomQrCode, setShowWecomQrCode] = useState(false);
  const [wecomConfig, setWecomConfig] = useState<WecomConfigResult | null>(null);
  const [feishuLoading, setFeishuLoading] = useState(false);
  const [showFeishuQrCode, setShowFeishuQrCode] = useState(false);
  const [feishuBootstrap, setFeishuBootstrap] = useState<FeishuAuthorizeUrlResult | null>(null);
  const [dingtalkLoading, setDingtalkLoading] = useState(false);
  const [showDingtalkQrCode, setShowDingtalkQrCode] = useState(false);
  const [dingtalkBootstrap, setDingtalkBootstrap] =
    useState<DingtalkAuthorizeUrlResult | null>(null);
  const [sendCodeLoading, setSendCodeLoading] = useState(false);
  const [registerLoading, setRegisterLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const wecomLoginPanelRef = useRef<{ unmount: () => void } | null>(null);
  const wecomContainerRef = useRef<HTMLDivElement>(null);
  const feishuContainerRef = useRef<HTMLDivElement>(null);
  const feishuGotoRef = useRef<string>("");
  const dingtalkContainerRef = useRef<HTMLDivElement>(null);

  const clearError = () => setErrorMessage(null);

  const handleSSOLogin = useCallback(async () => {
    clearError();
    setSsoLoading(true);
    try {
      const res = await getOidcAuthorizeUrl();
      const url = res?.data?.authorizationUrl;
      if (res?.code !== "200" || !res?.successResponse) {
        setErrorMessage(res?.message ?? "SSO 登录失败，请重试");
        return;
      }
      if (url) {
        window.location.href = url;
        return;
      }
      // 后端：已携带有效开发者 JWT（Cookie）时不再生成 IdP URL，视为已登录
      localStorage.setItem(DEVELOPER_TOKEN_KEY, DEVELOPER_COOKIE_SESSION_MARKER);
      navigate("/square");
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "SSO 登录失败，请重试");
    } finally {
      setSsoLoading(false);
    }
  }, [navigate]);

  const handleFeishuLogin = useCallback(async () => {
    clearError();
    setFeishuLoading(true);
    try {
      const res = await getFeishuAuthorizeUrl();
      if (res?.code !== "200" || !res?.successResponse) {
        setErrorMessage(res?.message ?? "飞书登录失败，请重试");
        return;
      }
      if (!res.data?.enabled) {
        setErrorMessage("飞书登录未启用，请联系管理员配置");
        return;
      }
      const d = res.data;
      if (!d.clientId || !d.redirectUri || !d.state) {
        setErrorMessage("飞书配置不完整，请联系管理员");
        return;
      }
      setFeishuBootstrap(d);
      setShowFeishuQrCode(true);
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "飞书登录失败，请重试");
    } finally {
      setFeishuLoading(false);
    }
  }, []);

  const closeFeishuQrCode = useCallback(() => {
    setShowFeishuQrCode(false);
    setFeishuBootstrap(null);
    feishuGotoRef.current = "";
    if (feishuContainerRef.current) {
      feishuContainerRef.current.innerHTML = "";
    }
  }, []);

  const handleDingtalkLogin = useCallback(async () => {
    clearError();
    setDingtalkLoading(true);
    try {
      const res = await getDingtalkAuthorizeUrl();
      if (res?.code !== "200" || !res?.successResponse) {
        setErrorMessage(res?.message ?? "钉钉登录失败，请重试");
        return;
      }
      if (!res.data?.enabled) {
        setErrorMessage("钉钉登录未启用，请联系管理员配置");
        return;
      }
      const d = res.data;
      if (!d.clientId || !d.redirectUri || !d.state) {
        setErrorMessage("钉钉配置不完整，请联系管理员");
        return;
      }
      setDingtalkBootstrap(d);
      setShowDingtalkQrCode(true);
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "钉钉登录失败，请重试");
    } finally {
      setDingtalkLoading(false);
    }
  }, []);

  const closeDingtalkQrCode = useCallback(() => {
    setShowDingtalkQrCode(false);
    setDingtalkBootstrap(null);
    if (dingtalkContainerRef.current) {
      dingtalkContainerRef.current.innerHTML = "";
    }
  }, []);

  const handleWecomLogin = useCallback(async () => {
    clearError();
    setWecomLoading(true);
    try {
      const res = await getWecomAuthorizeUrl();
      if (res?.code !== "200" || !res?.successResponse) {
        setErrorMessage(res?.message ?? "企业微信登录失败，请重试");
        return;
      }
      if (!res?.data?.enabled) {
        setErrorMessage("企业微信登录未启用，请联系管理员配置");
        return;
      }
      const config = res.data;
      if (!config.corpId || !config.agentId) {
        setErrorMessage("企业微信配置不完整，请联系管理员");
        return;
      }
      setWecomConfig(config);
      setShowWecomQrCode(true);
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "企业微信登录失败，请重试");
    } finally {
      setWecomLoading(false);
    }
  }, []);

  const handleWecomCodeCallback = useCallback(async (code: string) => {
    clearError();
    setWecomLoading(true);
    try {
      const res = await wecomCodeLogin(code);
      if (res?.code === "200" || res?.successResponse) {
        localStorage.setItem(DEVELOPER_TOKEN_KEY, DEVELOPER_COOKIE_SESSION_MARKER);
        navigate("/square");
      } else {
        setErrorMessage(res?.message ?? "企业微信登录失败，请重试");
      }
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "企业微信登录失败，请重试");
    } finally {
      setWecomLoading(false);
    }
  }, [navigate]);

  const closeWecomQrCode = useCallback(() => {
    if (wecomLoginPanelRef.current) {
      try { wecomLoginPanelRef.current.unmount(); } catch { /* ignore */ }
      wecomLoginPanelRef.current = null;
    }
    setShowWecomQrCode(false);
    setWecomConfig(null);
  }, []);

  useEffect(() => {
    if (!showWecomQrCode || !wecomConfig || !wecomContainerRef.current) return;

    let mounted = true;
    const initPanel = async () => {
      try {
        const ww = await import("@wecom/jssdk");
        if (!mounted || !wecomContainerRef.current) return;

        wecomContainerRef.current.innerHTML = "";

        const panel = ww.createWWLoginPanel({
          el: wecomContainerRef.current,
          params: {
            login_type: "CorpApp" as never,
            appid: wecomConfig.corpId!,
            agentid: wecomConfig.agentId!,
            redirect_uri: wecomConfig.redirectUri || window.location.origin,
            state: wecomConfig.state || "wecom_login",
            redirect_type: "callback" as never,
          },
          onLoginSuccess({ code }: { code: string }) {
            if (mounted) {
              handleWecomCodeCallback(code);
            }
          },
          onLoginFail(err: unknown) {
            if (mounted) {
              setErrorMessage("企业微信扫码失败，请重试");
              console.error("wecom login fail:", err);
            }
          },
        });
        wecomLoginPanelRef.current = panel;
      } catch (e) {
        if (mounted) {
          setErrorMessage("加载企业微信登录组件失败，请刷新页面重试");
          console.error("load @wecom/jssdk failed:", e);
        }
      }
    };

    initPanel();

    return () => {
      mounted = false;
      if (wecomLoginPanelRef.current) {
        try { wecomLoginPanelRef.current.unmount(); } catch { /* ignore */ }
        wecomLoginPanelRef.current = null;
      }
    };
  }, [showWecomQrCode, wecomConfig, handleWecomCodeCallback]);

  useEffect(() => {
    if (!showFeishuQrCode || !feishuBootstrap) return;

    let cancelled = false;
    let removeMessage: (() => void) | null = null;

    const run = async () => {
      try {
        await loadFeishuQrSdk();
        if (cancelled || !feishuContainerRef.current) return;

        const { clientId, redirectUri, state } = feishuBootstrap;
        if (!clientId || !redirectUri || !state) return;

        feishuContainerRef.current.innerHTML = "";
        const goto =
          "https://passport.feishu.cn/suite/passport/oauth/authorize" +
          `?client_id=${encodeURIComponent(clientId)}` +
          `&redirect_uri=${encodeURIComponent(redirectUri)}` +
          "&response_type=code" +
          `&state=${encodeURIComponent(state)}`;
        feishuGotoRef.current = goto;

        const QRLoginFn = window.QRLogin;
        if (typeof QRLoginFn !== "function") {
          if (!cancelled) {
            setErrorMessage("飞书登录组件未就绪，请刷新页面重试");
          }
          return;
        }

        const qrObj = QRLoginFn({
          id: "feishu_login_container",
          goto,
          width: "500",
          height: "500",
          style: "width:100%;max-width:500px;height:520px;margin:0 auto;",
        });

        const onMessage = (event: MessageEvent) => {
          try {
            if (!qrObj.matchOrigin(event.origin) || !qrObj.matchData(event.data)) {
              return;
            }
            const tmp = (event.data as { tmp_code?: string }).tmp_code;
            if (tmp && feishuGotoRef.current) {
              window.location.href = `${feishuGotoRef.current}&tmp_code=${encodeURIComponent(tmp)}`;
            }
          } catch {
            /* ignore malformed postMessage */
          }
        };
        window.addEventListener("message", onMessage);
        removeMessage = () => window.removeEventListener("message", onMessage);
      } catch (e) {
        if (!cancelled) {
          setErrorMessage("加载飞书登录组件失败，请刷新页面重试");
          console.error("feishu sdk:", e);
        }
      }
    };

    void run();

    return () => {
      cancelled = true;
      removeMessage?.();
      if (feishuContainerRef.current) {
        feishuContainerRef.current.innerHTML = "";
      }
    };
  }, [showFeishuQrCode, feishuBootstrap]);

  useEffect(() => {
    if (!showDingtalkQrCode || !dingtalkBootstrap) return;

    let cancelled = false;

    const run = async () => {
      try {
        await loadDingtalkDdloginScript();
        if (cancelled || !dingtalkContainerRef.current) return;

        const { clientId, redirectUri, state } = dingtalkBootstrap;
        if (!clientId || !redirectUri || !state) return;

        dingtalkContainerRef.current.innerHTML = "";

        const DTFrameLoginFn = window.DTFrameLogin;
        if (typeof DTFrameLoginFn !== "function") {
          if (!cancelled) {
            setErrorMessage("钉钉登录组件未就绪，请刷新页面重试");
          }
          return;
        }

        DTFrameLoginFn(
          { id: "dingtalk_login_container", width: 300, height: 300 },
          {
            redirect_uri: encodeURIComponent(redirectUri),
            client_id: clientId,
            scope: "openid",
            response_type: "code",
            state,
            prompt: "consent",
          },
          (loginResult) => {
            // DingTalk sometimes emits an intermediate "scan success" event:
            // {"success":false,"errorCode":"11041","errorMsg":"扫描成功"}
            // It is NOT a failure of the login flow. Ignore and wait for the next success payload.
            const maybeScanEvent =
              typeof loginResult === "object" && loginResult != null
                ? (loginResult as { success?: unknown; errorCode?: unknown; errorMsg?: unknown })
                : null;
            if (
              maybeScanEvent &&
              maybeScanEvent.success === false &&
              maybeScanEvent.errorCode === "11041" &&
              maybeScanEvent.errorMsg === "扫描成功"
            ) {
              return;
            }

            const target = resolveDingtalkCallbackNavigateUrl(loginResult);
            if (target) {
              void (async () => {
                try {
                  // IMPORTANT: keep user on current page if callback fails.
                  // Success → backend sets cookie and returns redirectUrl, then we navigate.
                  const ajaxUrl = appendQueryParam(target, "ajax", "1");
                  const resp = await fetch(ajaxUrl, {
                    method: "GET",
                    credentials: "include",
                    headers: { Accept: "application/json" },
                  });
                  const json = (await resp.json()) as {
                    code?: string;
                    message?: string;
                    successResponse?: boolean;
                    data?: { redirectUrl?: string };
                  };
                  if (!resp.ok || json?.code !== "200" || json?.successResponse !== true) {
                    setErrorMessage(json?.message || "钉钉登录失败，请重试");
                    return;
                  }
                  const redirectUrl = json?.data?.redirectUrl;
                  if (!redirectUrl) {
                    setErrorMessage("钉钉登录成功但缺少跳转地址，请重试");
                    return;
                  }
                  // Ensure route guard passes (cookie-based session).
                  localStorage.setItem(
                    DEVELOPER_TOKEN_KEY,
                    DEVELOPER_COOKIE_SESSION_MARKER,
                  );
                  navigate("/square");
                } catch (e) {
                  setErrorMessage(e instanceof Error ? e.message : "钉钉登录失败，请重试");
                }
              })();
              return;
            }
            const env = loginResult as DingtalkPassportQrEnvelope;
            if (env.result?.pass === false) {
              setErrorMessage(
                typeof env.message === "string" && env.message.trim()
                  ? env.message.trim()
                  : "钉钉扫码登录未通过，请重试",
              );
              return;
            }
            setErrorMessage("钉钉登录未返回有效跳转地址，请重试");
          },
          (errorMsg) => {
            setErrorMessage(errorMsg || "钉钉扫码登录失败，请重试");
          },
        );
      } catch (e) {
        if (!cancelled) {
          setErrorMessage("加载钉钉登录组件失败，请刷新页面重试");
          console.error("dingtalk ddlogin:", e);
        }
      }
    };

    void run();

    return () => {
      cancelled = true;
      if (dingtalkContainerRef.current) {
        dingtalkContainerRef.current.innerHTML = "";
      }
    };
  }, [showDingtalkQrCode, dingtalkBootstrap]);

  const handleSendCode = async () => {
    if (!formData.email) {
      setErrorMessage("请先输入邮箱");
      return;
    }
    clearError();
    setSendCodeLoading(true);
    try {
      await sendRegisterCode({ email: formData.email });
      setCodeSent(true);
      setCountdown(60);
      const timer = setInterval(() => {
        setCountdown((prev) => {
          if (prev <= 1) {
            clearInterval(timer);
            setCodeSent(false);
            return 0;
          }
          return prev - 1;
        });
      }, 1000);
    } catch (e) {
      setErrorMessage(
        e instanceof Error ? e.message : "验证码发送失败，请重试",
      );
    } finally {
      setSendCodeLoading(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    clearError();

    if (isLogin) {
      setLoginLoading(true);
      try {
        const res = await loginByEmail({
          email: formData.email,
          password: formData.password,
        });
        if (res?.code === "200") {
          localStorage.setItem(DEVELOPER_TOKEN_KEY, DEVELOPER_COOKIE_SESSION_MARKER);
          navigate("/square");
        } else {
          setErrorMessage(res?.message ?? "登录失败，请检查邮箱和密码后重试");
        }
      } catch (e) {
        setErrorMessage(
          e instanceof Error ? e.message : "登录失败，请检查邮箱和密码后重试",
        );
      } finally {
        setLoginLoading(false);
      }
      return;
    }

    if (formData.password !== formData.confirmPassword) {
      setErrorMessage("两次输入的密码不一致");
      return;
    }
    if (!formData.verificationCode) {
      setErrorMessage("请输入邮箱验证码");
      return;
    }

    setRegisterLoading(true);
    try {
      await register({
        name: formData.name,
        email: formData.email,
        password: formData.password,
        verificationCode: formData.verificationCode,
      });
      localStorage.setItem(DEVELOPER_TOKEN_KEY, "mock-after-register");
      navigate("/my-agents");
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : "注册失败，请重试");
    } finally {
      setRegisterLoading(false);
    }
  };

  // 回车键：SSO 页触发 SSO 登录；账号登录/注册表单内回车提交表单（全局监听）
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key !== "Enter") return;
      
      if (!showAccountLogin) {
        if (showWecomQrCode || showFeishuQrCode || showDingtalkQrCode) {
          return;
        }
        // SSO 模式：直接触发 SSO 登录
        e.preventDefault();
        handleSSOLogin();
      } else {
        // 账号登录/注册模式：触发表单提交
        e.preventDefault();
        const event = new Event("submit", {
          bubbles: true,
          cancelable: true,
        }) as unknown as React.FormEvent;
        handleSubmit(event);
      }
    };
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [
    showAccountLogin,
    showWecomQrCode,
    showFeishuQrCode,
    showDingtalkQrCode,
    handleSSOLogin,
    handleSubmit,
  ]);

  return (
    <div className="min-h-screen bg-white flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-4xl font-bold text-black mb-3 tracking-tight">
            FunAgent
          </h1>
          <p className="text-gray-600 text-lg">AI Agent 开发平台</p>
        </div>

        <div className="bg-white rounded-2xl shadow-lg p-8 border border-gray-200">
          {errorMessage && (
            <div className="mb-4 p-3 rounded-lg bg-red-50 border border-red-200 text-red-700 text-sm flex items-center justify-between">
              <span>{errorMessage}</span>
              <button
                type="button"
                onClick={clearError}
                className="text-red-600 hover:text-red-800 underline"
              >
                重试
              </button>
            </div>
          )}

          {showWecomQrCode ? (
            <>
              <div className="text-center mb-4">
                <h3 className="text-lg font-semibold text-gray-800">企业微信扫码登录</h3>
                <p className="text-sm text-gray-500 mt-1">请使用企业微信扫描下方二维码</p>
              </div>

              {wecomLoading && (
                <div className="text-center py-4 text-emerald-600 text-sm font-medium">
                  登录中，请稍候...
                </div>
              )}

              <div
                ref={wecomContainerRef}
                className="flex items-center justify-center min-h-[300px]"
              />

              <div className="text-center mt-4">
                <button
                  onClick={closeWecomQrCode}
                  className="text-sm text-gray-600 hover:text-black transition-colors flex items-center justify-center space-x-1 mx-auto"
                >
                  <ArrowLeft className="w-4 h-4" />
                  <span>返回其他登录方式</span>
                </button>
              </div>
            </>
          ) : showFeishuQrCode ? (
            <>
              <div className="text-center mb-4">
                <h3 className="text-lg font-semibold text-gray-800">飞书扫码登录</h3>
                <p className="text-sm text-gray-500 mt-1">请使用飞书扫描下方二维码</p>
              </div>

              {feishuLoading && (
                <div className="text-center py-4 text-blue-600 text-sm font-medium">
                  加载中，请稍候...
                </div>
              )}

              <div
                id="feishu_login_container"
                ref={feishuContainerRef}
                className="flex items-center justify-center min-h-[300px]"
              />

              <div className="text-center mt-4">
                <button
                  type="button"
                  onClick={closeFeishuQrCode}
                  className="text-sm text-gray-600 hover:text-black transition-colors flex items-center justify-center space-x-1 mx-auto"
                >
                  <ArrowLeft className="w-4 h-4" />
                  <span>返回其他登录方式</span>
                </button>
              </div>
            </>
          ) : showDingtalkQrCode ? (
            <>
              <div className="text-center mb-4">
                <h3 className="text-lg font-semibold text-gray-800">钉钉扫码登录</h3>
                <p className="text-sm text-gray-500 mt-1">请使用钉钉扫描下方二维码</p>
              </div>

              <div
                id="dingtalk_login_container"
                ref={dingtalkContainerRef}
                className="flex items-center justify-center min-h-[300px]"
              />

              <div className="text-center mt-4">
                <button
                  type="button"
                  onClick={closeDingtalkQrCode}
                  className="text-sm text-gray-600 hover:text-black transition-colors flex items-center justify-center space-x-1 mx-auto"
                >
                  <ArrowLeft className="w-4 h-4" />
                  <span>返回其他登录方式</span>
                </button>
              </div>
            </>
          ) : !showAccountLogin ? (
            <>
              <Button
                onClick={handleSSOLogin}
                disabled={ssoLoading}
                className="w-full mb-4 bg-black hover:bg-gray-800 text-white flex items-center justify-center space-x-2 h-12 text-base font-medium shadow-sm transition-all disabled:opacity-70 disabled:cursor-not-allowed"
              >
                <Shield className="w-5 h-5" />
                <span>{ssoLoading ? "登录中..." : "使用 SSO 登录"}</span>
                <ArrowRight className="w-4 h-4" />
              </Button>

              <Button
                onClick={handleWecomLogin}
                disabled={wecomLoading}
                className="w-full mb-4 bg-emerald-600 hover:bg-emerald-700 text-white flex items-center justify-center space-x-2 h-12 text-base font-medium shadow-sm transition-all disabled:opacity-70 disabled:cursor-not-allowed"
              >
                <svg className="w-5 h-5" viewBox="0 0 24 24" fill="currentColor">
                  <path d="M15.86 8.36c.29 0 .57.02.86.06C15.97 5.59 13.22 3.6 10 3.6 6.36 3.6 3.4 6.08 3.4 9.15c0 1.77.96 3.37 2.47 4.47l-.62 1.85 2.15-1.08c.75.21 1.43.32 2.15.32.28 0 .56-.02.84-.05a4.97 4.97 0 0 1-.19-1.36c0-2.77 2.56-5.03 5.66-5.03zM12.5 6.3c.46 0 .83.37.83.83s-.37.83-.83.83-.83-.37-.83-.83.37-.83.83-.83zm-5 0c.46 0 .83.37.83.83s-.37.83-.83.83-.83-.37-.83-.83.37-.83.83-.83zm13.1 6.93c0-2.56-2.56-4.63-5.43-4.63s-5.43 2.07-5.43 4.63 2.56 4.63 5.43 4.63c.64 0 1.26-.1 1.84-.28l1.66.83-.48-1.43c1.22-.9 2.01-2.22 2.01-3.75h-.6zm-7.23-.83c-.37 0-.67-.3-.67-.67s.3-.67.67-.67.67.3.67.67-.3.67-.67.67zm3.6 0c-.37 0-.67-.3-.67-.67s.3-.67.67-.67.67.3.67.67-.3.67-.67.67z"/>
                </svg>
                <span>{wecomLoading ? "加载中..." : "使用企业微信登录"}</span>
                <ArrowRight className="w-4 h-4" />
              </Button>

              <Button
                type="button"
                onClick={handleFeishuLogin}
                disabled={feishuLoading}
                className="w-full mb-6 bg-[#A855F7] hover:bg-[#9333EA] text-white flex items-center justify-center space-x-2 h-12 text-base font-medium shadow-sm transition-all disabled:opacity-70 disabled:cursor-not-allowed"
              >
                <svg
                  className="w-5 h-5 shrink-0"
                  viewBox="0 0 16 16"
                  fill="none"
                  aria-hidden
                >
                  <path
                    d="M8.5611 8.26287L8.59322 8.23075C8.6141 8.20988 8.63658 8.18739 8.65906 8.16652L8.70402 8.12316L8.8373 7.99148L9.02037 7.81324L9.17613 7.65908L9.32226 7.51456L9.47481 7.36361L9.61452 7.22551L9.81043 7.03281C9.84737 6.99588 9.8859 6.96055 9.92444 6.92522C9.9951 6.86099 10.069 6.79836 10.1428 6.73734C10.2119 6.68274 10.2825 6.62975 10.3548 6.57836C10.456 6.5061 10.5603 6.44026 10.6663 6.37603C10.7707 6.31501 10.8783 6.2572 10.9875 6.2026C11.0903 6.15282 11.1963 6.10625 11.3038 6.0645C11.3633 6.04041 11.4243 6.01954 11.4853 5.99866C11.5158 5.98903 11.5463 5.97779 11.5784 5.96815C11.3071 4.90028 10.8109 3.90468 10.122 3.04556C9.98868 2.88016 9.78634 2.78381 9.57438 2.78381H3.94598C3.88817 2.78381 3.84 2.83038 3.84 2.8898C3.84 2.92352 3.85605 2.95403 3.88335 2.97491C5.80391 4.38321 7.39689 6.19297 8.54826 8.27732L8.5611 8.26287Z"
                    fill="#00D6B9"
                  />
                  <path
                    d="M6.32424 13.2168C9.23077 13.2168 11.7631 11.6126 13.0831 9.24238C13.1297 9.15887 13.1747 9.07537 13.218 8.99026C13.1522 9.11712 13.0783 9.23917 12.9964 9.35478C12.9675 9.39493 12.9386 9.43508 12.9081 9.47522C12.8696 9.525 12.831 9.57157 12.7909 9.61814C12.7588 9.65507 12.7266 9.6904 12.6929 9.72573C12.6255 9.79638 12.5548 9.86383 12.4809 9.92646C12.4392 9.96178 12.3991 9.99551 12.3557 10.0276C12.3059 10.0662 12.2545 10.1031 12.2031 10.1368C12.171 10.1593 12.1373 10.1802 12.1036 10.2011C12.0699 10.2219 12.0345 10.2428 11.9976 10.2637C11.9253 10.3038 11.8499 10.3424 11.7744 10.3761C11.7085 10.405 11.6411 10.4323 11.5737 10.458C11.4998 10.4853 11.4259 10.5094 11.3488 10.5302C11.2348 10.5624 11.1208 10.5864 11.0036 10.6041C10.9201 10.617 10.8334 10.6266 10.7483 10.633C10.6583 10.6394 10.5668 10.641 10.4753 10.641C10.3741 10.6394 10.2729 10.633 10.1702 10.6218C10.0947 10.6137 10.0192 10.6025 9.94375 10.5897C9.87791 10.5784 9.81208 10.564 9.74624 10.5479C9.71091 10.5399 9.67719 10.5302 9.64186 10.5206C9.54551 10.4949 9.44916 10.4676 9.35281 10.4403C9.30464 10.4259 9.25646 10.413 9.20989 10.3986C9.13763 10.3777 9.06698 10.3552 8.99632 10.3327C8.93851 10.3151 8.8807 10.2958 8.82289 10.2765C8.76829 10.2589 8.71209 10.2412 8.65749 10.2219L8.54508 10.1834C8.50012 10.1673 8.45355 10.1513 8.40859 10.1352L8.31224 10.0999C8.24801 10.0774 8.18378 10.0533 8.12115 10.0292C8.08421 10.0148 8.04728 10.0019 8.01035 9.98748C7.96057 9.96821 7.91239 9.94894 7.86261 9.92967C7.81123 9.90879 7.75823 9.88792 7.70685 9.86704L7.60568 9.82529L7.48043 9.7739L7.38408 9.73376L7.28452 9.6904L7.1978 9.65186L7.11912 9.61653L7.03883 9.5796L6.95693 9.54106L6.85255 9.49288L6.74336 9.4415C6.70482 9.42223 6.66628 9.40456 6.62774 9.38529L6.52978 9.33712C4.80192 8.4748 3.24267 7.31218 1.92269 5.90227C1.88254 5.86052 1.8167 5.85731 1.77335 5.89746C1.75247 5.91673 1.73962 5.94563 1.73962 5.97454L1.74284 10.9413V11.3444C1.74284 11.5788 1.85845 11.7972 2.05276 11.9273C3.31654 12.772 4.80353 13.22 6.32424 13.2168Z"
                    fill="#3370FF"
                  />
                  <path
                    d="M14.8656 6.21539C13.8844 5.73525 12.7619 5.63248 11.7101 5.92795C11.6652 5.94079 11.6218 5.95364 11.5784 5.96649C11.5479 5.97612 11.5174 5.98576 11.4853 5.997C11.4243 6.01787 11.3633 6.04036 11.3039 6.06284C11.1963 6.10459 11.0919 6.15116 10.9875 6.20094C10.8783 6.25393 10.7707 6.31174 10.6663 6.37276C10.5588 6.43539 10.456 6.50283 10.3548 6.57509C10.2825 6.62648 10.2119 6.67947 10.1428 6.73407C10.0674 6.79509 9.99511 6.85611 9.92445 6.92195C9.88591 6.95728 9.84898 6.99261 9.81044 7.02954L9.61453 7.22224L9.47482 7.36034L9.32227 7.51129L9.17614 7.65581L9.02038 7.80997L8.83892 7.98982L8.70564 8.1215L8.66067 8.16485C8.6398 8.18573 8.61732 8.20821 8.59483 8.22909L8.56272 8.2612L8.51294 8.30777C8.49367 8.32544 8.476 8.34149 8.45673 8.35916C7.97338 8.80397 7.43383 9.18455 6.85413 9.49447L6.9585 9.54265L7.0404 9.58119L7.12069 9.61812L7.19938 9.65345L7.28609 9.69199L7.38565 9.73534L7.482 9.77549L7.60725 9.82688L7.70842 9.86863C7.75981 9.8895 7.8128 9.91038 7.86419 9.93125C7.91236 9.95052 7.96214 9.9698 8.01192 9.98907C8.04886 10.0035 8.08579 10.0164 8.12272 10.0308C8.18696 10.0549 8.25119 10.0774 8.31382 10.1015L8.41016 10.1368C8.45513 10.1529 8.50009 10.1689 8.54666 10.185L8.65907 10.2235C8.71366 10.2412 8.76826 10.2604 8.82447 10.2781C8.88228 10.2974 8.94008 10.315 8.99789 10.3343C9.06855 10.3568 9.14081 10.3777 9.21147 10.4002C9.25964 10.4146 9.30782 10.4291 9.35439 10.4419C9.45073 10.4692 9.54708 10.4965 9.64343 10.5222C9.67876 10.5318 9.71248 10.5399 9.74781 10.5495C9.81365 10.5656 9.87949 10.5784 9.94533 10.5912C10.0208 10.6041 10.0963 10.6153 10.1717 10.6234C10.2745 10.6346 10.3757 10.641 10.4769 10.6426C10.5684 10.6442 10.6599 10.641 10.7498 10.6346C10.8366 10.6282 10.9217 10.6185 11.0052 10.6057C11.1208 10.588 11.2364 10.5623 11.3504 10.5318C11.4259 10.511 11.5014 10.4869 11.5752 10.4596C11.6427 10.4355 11.7101 10.4082 11.776 10.3777C11.8514 10.344 11.9269 10.3054 11.9992 10.2653C12.0345 10.246 12.0698 10.2251 12.1052 10.2026C12.1405 10.1818 12.1726 10.1593 12.2047 10.1384C12.2561 10.1031 12.3075 10.0677 12.3573 10.0292C12.4006 9.99709 12.4424 9.96337 12.4825 9.92804C12.5548 9.86542 12.6254 9.79797 12.6929 9.72732C12.7266 9.69199 12.7587 9.65666 12.7908 9.61973C12.831 9.57316 12.8711 9.52498 12.9081 9.47681C12.9386 9.43827 12.9675 9.39812 12.9964 9.35637C13.0767 9.24075 13.1505 9.12032 13.2164 8.99506L13.2919 8.84572L13.9631 7.50807L13.9711 7.49202C14.1927 7.01348 14.4946 6.58312 14.8656 6.21539Z"
                    fill="#133C9A"
                  />
                </svg>
                <span>{feishuLoading ? "加载中..." : "使用飞书登录"}</span>
                <ArrowRight className="w-4 h-4" />
              </Button>

              <Button
                type="button"
                onClick={handleDingtalkLogin}
                disabled={dingtalkLoading}
                className="w-full mb-6 bg-[#0089FF] hover:bg-[#0078E6] text-white flex items-center justify-center space-x-2 h-12 text-base font-medium shadow-sm transition-all disabled:opacity-70 disabled:cursor-not-allowed"
              >
                {/* 钉钉应用图标：1024 矢量 viewBox，蓝底 #0089FF + 白色图形 */}
                <svg
                  className="w-5 h-5 shrink-0"
                  viewBox="0 0 1024 1024"
                  aria-hidden
                >
                  <path
                    fill="#0089FF"
                    d="M1024 155.733C1024 70.4 953.6 0 868.267 0H155.733C70.4 0 0 70.4 0 155.733v712.534C0 953.6 70.4 1024 155.733 1024h712.534C953.6 1024 1024 953.6 1024 868.267V155.733z"
                  />
                  <path
                    fill="#fff"
                    d="M810.667 422.4c-2.134 6.4-4.267 14.933-8.534 23.467C774.4 505.6 701.867 620.8 701.867 620.8l-21.334 36.267h102.4L588.8 915.2l44.8-174.933h-78.933l27.733-115.2c-23.467 6.4-49.067 12.8-81.067 23.466 0 0-42.666 25.6-121.6-46.933 0 0-53.333-46.933-23.466-59.733 12.8-4.267 64-10.667 104.533-17.067 55.467-6.4 87.467-10.667 87.467-10.667s-168.534 2.134-206.934-4.266c-40.533-6.4-89.6-72.534-100.266-132.267 0 0-17.067-32 36.266-17.067s268.8 59.734 268.8 59.734-281.6-87.467-300.8-108.8c-19.2-21.334-55.466-115.2-51.2-172.8 0 0 2.134-14.934 17.067-10.667 0 0 209.067 96 352 147.2 140.8 53.333 264.533 81.067 247.467 147.2z"
                  />
                </svg>
                <span>{dingtalkLoading ? "加载中..." : "使用钉钉登录"}</span>
                <ArrowRight className="w-4 h-4" />
              </Button>

              <div className="text-center">
                <button
                  onClick={() => {
                    setShowAccountLogin(true);
                    clearError();
                  }}
                  className="text-sm text-gray-600 hover:text-black transition-colors underline"
                >
                  其他登录方式
                </button>
              </div>
            </>
          ) : (
            <>
              {/* <div className="flex items-center justify-center space-x-1 bg-gray-100 rounded-lg p-1 mb-6">
                <button
                  type="button"
                  onClick={() => {
                    setIsLogin(true);
                    clearError();
                  }}
                  className={`flex-1 px-4 py-2.5 rounded-md text-sm font-medium transition-all ${
                    isLogin
                      ? "bg-black text-white shadow-sm"
                      : "text-gray-600 hover:text-black"
                  }`}
                >
                  登录
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setIsLogin(false);
                    clearError();
                  }}
                  className={`flex-1 px-4 py-2.5 rounded-md text-sm font-medium transition-all ${
                    !isLogin
                      ? "bg-black text-white shadow-sm"
                      : "text-gray-600 hover:text-black"
                  }`}
                >
                  注册
                </button>
              </div> */}

              <form onSubmit={handleSubmit} className="space-y-4">
                {!isLogin && (
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      姓名
                    </label>
                    <div className="relative">
                      <User className="absolute left-3 top-1/2 transform -translate-y-1/2 w-5 h-5 text-gray-400" />
                      <Input
                        type="text"
                        value={formData.name}
                        onChange={(e) =>
                          setFormData({ ...formData, name: e.target.value })
                        }
                        placeholder="请输入姓名"
                        className="pl-10 border-gray-300 focus:border-black focus:ring-black"
                        required
                      />
                    </div>
                  </div>
                )}

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    邮箱
                  </label>
                  <div className="relative">
                    <Mail className="absolute left-3 top-1/2 transform -translate-y-1/2 w-5 h-5 text-gray-400" />
                    <Input
                      type="email"
                      value={formData.email}
                      onChange={(e) =>
                        setFormData({ ...formData, email: e.target.value })
                      }
                      placeholder="请输入邮箱"
                      className="pl-10 border-gray-300 focus:border-black focus:ring-black"
                      required
                    />
                  </div>
                </div>

                {!isLogin && (
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      邮箱验证码
                    </label>
                    <div className="flex space-x-2">
                      <div className="relative flex-1">
                        <Mail className="absolute left-3 top-1/2 transform -translate-y-1/2 w-5 h-5 text-gray-400" />
                        <Input
                          type="text"
                          value={formData.verificationCode}
                          onChange={(e) =>
                            setFormData({
                              ...formData,
                              verificationCode: e.target.value,
                            })
                          }
                          placeholder="请输入验证码"
                          className="pl-10 border-gray-300 focus:border-black focus:ring-black"
                          required
                        />
                      </div>
                      <Button
                        type="button"
                        onClick={handleSendCode}
                        disabled={countdown > 0 || sendCodeLoading}
                        className="bg-gray-900 hover:bg-gray-800 text-white px-4 whitespace-nowrap disabled:bg-gray-400 disabled:cursor-not-allowed"
                      >
                        {sendCodeLoading
                          ? "发送中..."
                          : countdown > 0
                            ? `${countdown}s`
                            : "发送验证码"}
                      </Button>
                    </div>
                  </div>
                )}

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    密码
                  </label>
                  <div className="relative">
                    <Lock className="absolute left-3 top-1/2 transform -translate-y-1/2 w-5 h-5 text-gray-400" />
                    <Input
                      type="password"
                      value={formData.password}
                      onChange={(e) =>
                        setFormData({ ...formData, password: e.target.value })
                      }
                      placeholder="请输入密码"
                      className="pl-10 border-gray-300 focus:border-black focus:ring-black"
                      required
                    />
                  </div>
                </div>

                {!isLogin && (
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      确认密码
                    </label>
                    <div className="relative">
                      <Lock className="absolute left-3 top-1/2 transform -translate-y-1/2 w-5 h-5 text-gray-400" />
                      <Input
                        type="password"
                        value={formData.confirmPassword}
                        onChange={(e) =>
                          setFormData({
                            ...formData,
                            confirmPassword: e.target.value,
                          })
                        }
                        placeholder="请再次输入密码"
                        className="pl-10 border-gray-300 focus:border-black focus:ring-black"
                        required
                      />
                    </div>
                  </div>
                )}

                {isLogin && (
                  <div className="flex items-center justify-between text-sm">
                    <label className="flex items-center space-x-2 cursor-pointer">
                      <input
                        type="checkbox"
                        className="w-4 h-4 text-black border-gray-300 rounded focus:ring-black"
                      />
                      <span className="text-gray-600">记住我</span>
                    </label>
                    <a
                      href="#"
                      className="text-black hover:text-gray-700 transition-colors"
                    >
                      忘记密码？
                    </a>
                  </div>
                )}

                <Button
                  type="submit"
                  disabled={isLogin ? loginLoading : registerLoading}
                  className="w-full bg-black hover:bg-gray-800 text-white h-11 text-base font-medium shadow-sm transition-all disabled:opacity-70 disabled:cursor-not-allowed"
                >
                  {isLogin
                    ? loginLoading
                      ? "登录中..."
                      : "登录"
                    : registerLoading
                      ? "注册中..."
                      : "注册"}
                </Button>
              </form>

              {!isLogin && (
                <p className="text-xs text-gray-500 text-center mt-4">
                  注册即表示您同意我们的
                  <a href="#" className="text-black hover:text-gray-700">
                    {" "}
                    服务条款{" "}
                  </a>
                  和
                  <a href="#" className="text-black hover:text-gray-700">
                    {" "}
                    隐私政策
                  </a>
                </p>
              )}

              <div className="text-center mt-4">
                <button
                  onClick={() => {
                    setShowAccountLogin(false);
                    clearError();
                  }}
                  className="text-sm text-gray-600 hover:text-black transition-colors"
                >
                  ← 返回 SSO 登录
                </button>
              </div>
            </>
          )}
        </div>

        <p className="text-center text-sm text-gray-500 mt-6">
          版权所有 © 2026 阿里巴巴集团控股有限公司（Alibaba Group Holding Limited）。
          Copyright 2026 Alibaba Group Holding Limited. SPDX-License-Identifier: Apache-2.0
        </p>
      </div>
    </div>
  );
};
