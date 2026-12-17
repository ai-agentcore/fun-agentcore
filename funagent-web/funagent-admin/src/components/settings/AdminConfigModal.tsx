import React, { useEffect, useState } from "react";
import { X, Shield, Eye, EyeOff } from "lucide-react";
import { Button } from "../ui/button";
import { UpdateAdminPasswordPayload } from "../../services/settings";

/** 校验新密码：至少8位，包含字母、数字和特殊字符 */
function validateNewPassword(password: string): string | null {
  if (password.length < 8) {
    return "密码长度至少8位";
  }
  if (!/[a-zA-Z]/.test(password)) {
    return "密码须包含字母";
  }
  if (!/\d/.test(password)) {
    return "密码须包含数字";
  }
  if (!/[!@#$%^&*()_+\-=[\]{};':"\\|,.<>/?]/.test(password)) {
    return "密码须包含特殊字符（如 !@#$%^&* 等）";
  }
  return null;
}

interface AdminConfigModalProps {
  isOpen: boolean;
  onClose: () => void;
  isSaving: boolean;
  saveError: string | null;
  username: string;
  onSave: (config: UpdateAdminPasswordPayload) => Promise<void>;
}

const AdminConfigModal: React.FC<AdminConfigModalProps> = ({
  isOpen,
  onClose,
  isSaving,
  saveError,
  username,
  onSave,
}) => {
  const [config, setConfig] = useState({
    password: "",
    confirmPassword: "",
  });
  const [validationError, setValidationError] = useState<string | null>(null);
  /** 新密码是否显示明文，默认脱敏 */
  const [showNewPasswordPlain, setShowNewPasswordPlain] = useState(false);
  /** 确认密码是否显示明文，默认脱敏 */
  const [showConfirmPasswordPlain, setShowConfirmPasswordPlain] =
    useState(false);

  useEffect(() => {
    if (isOpen) setValidationError(null);
  }, [isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setValidationError(null);
    if (config.password !== config.confirmPassword) {
      setValidationError("两次输入的密码不一致");
      return;
    }
    const pwdError = validateNewPassword(config.password);
    if (pwdError) {
      setValidationError(pwdError);
      return;
    }
    try {
      await onSave({ password: config.password });
      setConfig({ password: "", confirmPassword: "" });
      onClose();
    } catch (_error) {
      // error message is rendered by saveError prop
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="absolute inset-0 bg-black/50" onClick={onClose}></div>
      <div className="relative bg-white rounded-lg shadow-xl w-full max-w-lg mx-4 p-6">
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <Shield className="w-6 h-6 text-gray-700" />
            <h2 className="text-xl font-semibold text-gray-900">
              修改管理员密码
            </h2>
          </div>
          <button
            onClick={onClose}
            disabled={isSaving}
            title="关闭弹窗"
            className="p-2 hover:bg-gray-100 rounded-md transition-colors"
          >
            <X size={20} className="text-gray-500" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {(saveError || validationError) && (
            <div className="p-3 bg-red-50 border border-red-200 rounded-lg">
              <p className="text-xs text-red-600">
                {saveError ?? validationError}
              </p>
              <p className="text-xs text-red-500 mt-1">请修正后重试</p>
            </div>
          )}

          <div>
            <label className="block text-sm font-medium text-gray-900 mb-2">
              管理员用户名
            </label>
            <input
              type="text"
              title="管理员用户名"
              value={username}
              disabled
              className="w-full px-4 py-2 border border-gray-300 rounded-md bg-gray-50 text-gray-500"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-900 mb-2">
              新密码
            </label>
            <div className="flex items-center gap-2">
              <input
                type={showNewPasswordPlain ? "text" : "password"}
                title="新密码"
                value={config.password}
                onChange={(e) =>
                  setConfig({ ...config, password: e.target.value })
                }
                placeholder="请输入新密码"
                disabled={isSaving}
                className="flex-1 px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
                required
              />
              <button
                type="button"
                role="switch"
                aria-checked={showNewPasswordPlain}
                aria-label={showNewPasswordPlain ? "隐藏密码" : "显示密码"}
                title={showNewPasswordPlain ? "隐藏密码" : "显示密码"}
                onClick={() => setShowNewPasswordPlain((v) => !v)}
                className="flex items-center gap-1.5 shrink-0 px-2 py-2 text-sm text-gray-600 hover:text-gray-900 focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-1 rounded"
              >
                {showNewPasswordPlain ? (
                  <EyeOff className="w-4 h-4" />
                ) : (
                  <Eye className="w-4 h-4" />
                )}
                <span>{showNewPasswordPlain ? "隐藏密码" : "显示密码"}</span>
              </button>
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-900 mb-2">
              确认密码
            </label>
            <div className="flex items-center gap-2">
              <input
                type={showConfirmPasswordPlain ? "text" : "password"}
                title="确认密码"
                value={config.confirmPassword}
                onChange={(e) =>
                  setConfig({ ...config, confirmPassword: e.target.value })
                }
                placeholder="请再次输入新密码"
                disabled={isSaving}
                className="flex-1 px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
                required
              />
              <button
                type="button"
                role="switch"
                aria-checked={showConfirmPasswordPlain}
                aria-label={showConfirmPasswordPlain ? "隐藏密码" : "显示密码"}
                title={showConfirmPasswordPlain ? "隐藏密码" : "显示密码"}
                onClick={() => setShowConfirmPasswordPlain((v) => !v)}
                className="flex items-center gap-1.5 shrink-0 px-2 py-2 text-sm text-gray-600 hover:text-gray-900 focus:outline-none focus:ring-2 focus:ring-gray-900 focus:ring-offset-1 rounded"
              >
                {showConfirmPasswordPlain ? (
                  <EyeOff className="w-4 h-4" />
                ) : (
                  <Eye className="w-4 h-4" />
                )}
                <span>
                  {showConfirmPasswordPlain ? "隐藏密码" : "显示密码"}
                </span>
              </button>
            </div>
          </div>

          <div className="p-3 bg-gray-50 rounded-lg border border-gray-200">
            <p className="text-xs text-red-600">
              密码长度至少8位，包含字母、数字和特殊字符
            </p>
          </div>

          <div className="flex gap-3 pt-4">
            <Button
              type="button"
              variant="outline"
              className="flex-1"
              onClick={onClose}
              disabled={isSaving}
            >
              取消
            </Button>
            <Button type="submit" className="flex-1" disabled={isSaving}>
              {isSaving ? "保存中..." : "保存"}
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default AdminConfigModal;
