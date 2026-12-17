import React, { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { LogIn } from "lucide-react";
import { AuthServiceError, LoginRequest, loginAdmin } from "../services/auth";
import {
  useErrorModal,
  errorToModalOptions,
} from "../contexts/ErrorModalContext";

const isMockMode = (): boolean =>
  typeof __MOCK_API__ !== "undefined" && __MOCK_API__;

const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const { showError } = useErrorModal();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [lastPayload, setLastPayload] = useState<LoginRequest | null>(null);

  const submitLogin = async (payload: LoginRequest) => {
    setIsSubmitting(true);
    setErrorMessage(null);
    setLastPayload(payload);

    try {
      const result = await loginAdmin(payload);
      localStorage.setItem("admin_token", result.token);
      localStorage.setItem("admin_profile", JSON.stringify(result.admin));
      navigate("/overview");
    } catch (error) {
      if (error instanceof AuthServiceError) {
        setErrorMessage(error.message);
      } else {
        setErrorMessage("登录失败，请重试");
      }
      showError({
        ...errorToModalOptions(error),
        title: "登录失败",
        showRefresh: false,
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();

    const trimmedUsername = username.trim();
    const trimmedPassword = password.trim();

    if (!trimmedUsername || !trimmedPassword) {
      setErrorMessage("请输入用户名和密码");
      return;
    }
    await submitLogin({
      username: trimmedUsername,
      password: trimmedPassword,
    });
  };

  const handleRetry = async () => {
    if (!lastPayload) {
      return;
    }
    await submitLogin(lastPayload);
  };

  // 监听全局回车事件，触发登录
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Enter") {
        e.preventDefault();
        const trimmedUsername = username.trim();
        const trimmedPassword = password.trim();
        if (!trimmedUsername || !trimmedPassword) {
          setErrorMessage("请输入用户名和密码");
          return;
        }
        void submitLogin({
          username: trimmedUsername,
          password: trimmedPassword,
        });
      }
    };
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [username, password]);

  return (
    <div className="min-h-screen bg-white flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-foreground mb-2">
            FunAgent 管理后台
          </h1>
          <p className="text-muted-foreground">请登录您的账户</p>
          {isMockMode() && (
            <p className="text-xs text-muted-foreground mt-2">
              Mock 场景：`localStorage.mock_login_scenario=success|empty|error`
            </p>
          )}
        </div>

        <div className="bg-card border border-border rounded-lg p-8 shadow-sm">
          <form onSubmit={handleLogin} className="space-y-6">
            <div>
              <label className="block text-sm font-medium text-foreground mb-2">
                用户名
              </label>
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                disabled={isSubmitting}
                className="w-full px-4 py-2 border border-input rounded-md focus:outline-none focus:ring-2 focus:ring-ring bg-background"
                placeholder="请输入用户名"
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-foreground mb-2">
                密码
              </label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                disabled={isSubmitting}
                className="w-full px-4 py-2 border border-input rounded-md focus:outline-none focus:ring-2 focus:ring-ring bg-background"
                placeholder="请输入密码"
              />
            </div>

            {errorMessage && (
              <div className="rounded-md border border-red-200 bg-red-50 px-3 py-2 space-y-2">
                <p className="text-sm text-red-700">{errorMessage}</p>
                {lastPayload && (
                  <button
                    type="button"
                    disabled={isSubmitting}
                    className="text-xs text-red-700 underline disabled:opacity-60"
                    onClick={() => void handleRetry()}
                  >
                    重试登录
                  </button>
                )}
              </div>
            )}

            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full bg-primary text-primary-foreground py-2 px-4 rounded-md hover:bg-primary/90 transition-colors flex items-center justify-center gap-2 font-medium"
            >
              <LogIn size={20} />
              {isSubmitting ? "登录中..." : "登录"}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;
