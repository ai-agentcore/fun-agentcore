import React, { useState } from "react";
import { X, Key, Lock, Shield, Eye, EyeOff } from "lucide-react";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import type { DeveloperDetailResult } from "../api/types";
import { updateDeveloperPassword } from "../api/auth";

/** 校验新密码：至少8位，包含字母、数字和特殊字符 */
function validateNewPassword(password: string): string | null {
  if (password.length < 8) return "密码长度至少8位";
  if (!/[a-zA-Z]/.test(password)) return "密码须包含字母";
  if (!/\d/.test(password)) return "密码须包含数字";
  if (!/[!@#$%^&*()_+\-=[\]{};':"\\|,.<>/?]/.test(password))
    return "密码须包含特殊字符（如 !@#$%^&* 等）";
  return null;
}

interface ProfileModalProps {
  isOpen: boolean;
  onClose: () => void;
  userInfo: DeveloperDetailResult | null;
}

function formatDateTime(iso?: string): string {
  if (!iso) return "—";
  try {
    const d = new Date(iso);
    return Number.isNaN(d.getTime()) ? iso : d.toLocaleString("zh-CN");
  } catch {
    return iso;
  }
}

export const ProfileModal: React.FC<ProfileModalProps> = ({
  isOpen,
  onClose,
  userInfo,
}) => {
  const [activeTab, setActiveTab] = useState<"profile" | "security">("profile");
  const [passwordData, setPasswordData] = useState({
    newPassword: "",
    confirmPassword: "",
  });
  const [showNewPasswordPlain, setShowNewPasswordPlain] = useState(false);
  const [showConfirmPasswordPlain, setShowConfirmPasswordPlain] = useState(false);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [passwordSuccess, setPasswordSuccess] = useState<string | null>(null);
  const [isChangingPassword, setIsChangingPassword] = useState(false);

  if (!isOpen) return null;

  const handleChangePassword = async () => {
    setPasswordError(null);
    setPasswordSuccess(null);
    if (!passwordData.newPassword || !passwordData.confirmPassword) {
      setPasswordError("请填写新密码和确认新密码");
      return;
    }
    if (passwordData.newPassword !== passwordData.confirmPassword) {
      setPasswordError("两次输入的新密码不一致");
      return;
    }
    const pwdError = validateNewPassword(passwordData.newPassword);
    if (pwdError) {
      setPasswordError(pwdError);
      return;
    }
    setIsChangingPassword(true);
    try {
      await updateDeveloperPassword({ newPassword: passwordData.newPassword });
      setPasswordSuccess("密码修改成功");
      setPasswordData({ newPassword: "", confirmPassword: "" });
    } catch (err) {
      setPasswordError(
        err instanceof Error ? err.message : "修改失败，请稍后重试",
      );
    } finally {
      setIsChangingPassword(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-white rounded-lg shadow-xl w-full max-w-2xl mx-4 max-h-[90vh] overflow-hidden flex flex-col">
        <div className="px-6 py-4 border-b border-gray-200">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-lg font-semibold text-gray-900">个人资料</h2>
            <button
              onClick={onClose}
              className="p-1 hover:bg-gray-100 rounded-lg transition-colors"
            >
              <X className="w-5 h-5 text-gray-500" />
            </button>
          </div>
          <div className="flex space-x-1 bg-gray-100 rounded-lg p-1">
            <button
              onClick={() => setActiveTab("profile")}
              className={`flex-1 px-4 py-2 rounded-md text-sm font-medium transition-colors ${
                activeTab === "profile"
                  ? "bg-white text-gray-900 shadow-sm"
                  : "text-gray-600 hover:text-gray-900"
              }`}
            >
              基本信息
            </button>
            <button
              onClick={() => setActiveTab("security")}
              className={`flex-1 px-4 py-2 rounded-md text-sm font-medium transition-colors ${
                activeTab === "security"
                  ? "bg-white text-gray-900 shadow-sm"
                  : "text-gray-600 hover:text-gray-900"
              }`}
            >
              账号安全
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-6">
          {activeTab === "profile" && (
            <div className="space-y-6">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  姓名
                </label>
                <p className="text-sm text-gray-900">
                  {userInfo?.userName ?? "—"}
                </p>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  邮箱
                </label>
                <p className="text-sm text-gray-900">
                  {userInfo?.email ?? "—"}
                </p>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  上次登陆时间
                </label>
                <p className="text-sm text-gray-900">
                  {formatDateTime(userInfo?.lastLoginAt)}
                </p>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  创建时间
                </label>
                <p className="text-sm text-gray-900">
                  {formatDateTime(userInfo?.createdAt)}
                </p>
              </div>
            </div>
          )}

          {activeTab === "security" && (
            <div className="space-y-6">
              <div className="bg-gray-100 border border-gray-300 rounded-lg p-4">
                <div className="flex items-start space-x-3">
                  <Shield className="w-5 h-5 text-gray-900 mt-0.5" />
                  <div className="flex-1">
                    <h4 className="text-sm font-medium text-gray-900 mb-1">
                      账号安全提示
                    </h4>
                    <p className="text-sm text-gray-700">
                      为了保护您的账号安全，建议定期修改密码，并使用强密码（至少8位，包含字母、数字和特殊字符）。
                    </p>
                  </div>
                </div>
              </div>

              <div className="border border-gray-200 rounded-lg p-6">
                <div className="flex items-center space-x-3 mb-6">
                  <div className="w-10 h-10 rounded-lg bg-gray-900 flex items-center justify-center">
                    <Key className="w-5 h-5 text-white" />
                  </div>
                  <div>
                    <h3 className="text-sm font-semibold text-gray-900">
                      修改密码
                    </h3>
                    <p className="text-xs text-gray-500 mt-0.5">
                      定期修改密码可以提高账号安全性
                    </p>
                  </div>
                </div>

                <div className="space-y-4">
                  {(passwordError || passwordSuccess) && (
                    <div
                      className={`p-3 rounded-lg border text-sm ${
                        passwordError
                          ? "bg-red-50 border-red-200 text-red-600"
                          : "bg-green-50 border-green-200 text-green-700"
                      }`}
                    >
                      {passwordError ?? passwordSuccess}
                    </div>
                  )}
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      新密码
                    </label>
                    <div className="flex items-center gap-2">
                      <Input
                        type={showNewPasswordPlain ? "text" : "password"}
                        value={passwordData.newPassword}
                        onChange={(e) =>
                          setPasswordData({
                            ...passwordData,
                            newPassword: e.target.value,
                          })
                        }
                        placeholder="请输入新密码（至少8位，含字母、数字、特殊字符）"
                        disabled={isChangingPassword}
                        className="flex-1"
                      />
                      <button
                        type="button"
                        role="switch"
                        aria-label={
                          showNewPasswordPlain ? "隐藏密码" : "显示密码"
                        }
                        title={showNewPasswordPlain ? "隐藏密码" : "显示密码"}
                        onClick={() => setShowNewPasswordPlain((v) => !v)}
                        className="shrink-0 flex items-center gap-1.5 px-2 py-2 text-sm text-gray-600 hover:text-gray-900 rounded focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-1"
                      >
                        {showNewPasswordPlain ? (
                          <EyeOff className="w-4 h-4" />
                        ) : (
                          <Eye className="w-4 h-4" />
                        )}
                        <span>
                          {showNewPasswordPlain ? "隐藏密码" : "显示密码"}
                        </span>
                      </button>
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      确认新密码
                    </label>
                    <div className="flex items-center gap-2">
                      <Input
                        type={showConfirmPasswordPlain ? "text" : "password"}
                        value={passwordData.confirmPassword}
                        onChange={(e) =>
                          setPasswordData({
                            ...passwordData,
                            confirmPassword: e.target.value,
                          })
                        }
                        placeholder="请再次输入新密码"
                        disabled={isChangingPassword}
                        className="flex-1"
                      />
                      <button
                        type="button"
                        role="switch"
                        aria-label={
                          showConfirmPasswordPlain
                            ? "隐藏密码"
                            : "显示密码"
                        }
                        title={
                          showConfirmPasswordPlain
                            ? "隐藏密码"
                            : "显示密码"
                        }
                        onClick={() =>
                          setShowConfirmPasswordPlain((v) => !v)
                        }
                        className="shrink-0 flex items-center gap-1.5 px-2 py-2 text-sm text-gray-600 hover:text-gray-900 rounded focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-1"
                      >
                        {showConfirmPasswordPlain ? (
                          <EyeOff className="w-4 h-4" />
                        ) : (
                          <Eye className="w-4 h-4" />
                        )}
                        <span>
                          {showConfirmPasswordPlain
                            ? "隐藏密码"
                            : "显示密码"}
                        </span>
                      </button>
                    </div>
                  </div>
                  <p className="text-xs text-gray-500">
                    密码长度至少8位，包含字母、数字和特殊字符
                  </p>
                  <Button
                    onClick={handleChangePassword}
                    disabled={isChangingPassword}
                    className="w-full bg-gray-900 hover:bg-gray-800 text-white"
                  >
                    <Lock className="w-4 h-4 mr-2" />
                    {isChangingPassword ? "提交中..." : "修改密码"}
                  </Button>
                </div>
              </div>
            </div>
          )}
        </div>

        <div className="flex items-center justify-end px-6 py-4 border-t border-gray-200 bg-gray-50">
          <Button onClick={onClose} variant="outline">
            关闭
          </Button>
        </div>
      </div>
    </div>
  );
};
