import React, { useEffect, useState } from "react";
import { X, Mail } from "lucide-react";
import { Button } from "../ui/button";
import { EmailConfig, UpdateEmailConfigPayload } from "../../services/settings";

interface EmailConfigModalProps {
  isOpen: boolean;
  onClose: () => void;
  isSaving: boolean;
  saveError: string | null;
  initialValue: EmailConfig;
  onSave: (config: UpdateEmailConfigPayload) => Promise<void>;
}

const EmailConfigModal: React.FC<EmailConfigModalProps> = ({
  isOpen,
  onClose,
  isSaving,
  saveError,
  initialValue,
  onSave,
}) => {
  const [config, setConfig] = useState<UpdateEmailConfigPayload>({
    smtpServer: initialValue.smtpServer,
    smtpPort: initialValue.smtpPort,
    senderEmail: initialValue.senderEmail,
    senderName: initialValue.senderName,
    emailAccount: initialValue.emailAccount,
    password: "",
    encryption: initialValue.encryption,
  });

  useEffect(() => {
    if (isOpen) {
      setConfig({
        smtpServer: initialValue.smtpServer,
        smtpPort: initialValue.smtpPort,
        senderEmail: initialValue.senderEmail,
        senderName: initialValue.senderName,
        emailAccount: initialValue.emailAccount,
        password: "",
        encryption: initialValue.encryption,
      });
    }
  }, [isOpen, initialValue]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await onSave(config);
      onClose();
    } catch (_error) {
      // error message is rendered by saveError prop
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="absolute inset-0 bg-black/50" onClick={onClose}></div>
      <div className="relative bg-white rounded-lg shadow-xl w-full max-w-2xl mx-4 p-6 max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <Mail className="w-6 h-6 text-gray-700" />
            <h2 className="text-xl font-semibold text-gray-900">
              编辑邮件服务配置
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
          <div className="p-3 bg-gray-50 rounded-lg border border-gray-200">
            <p className="text-xs text-gray-600">
              用于发送验证码、通知邮件等系统邮件
            </p>
          </div>

          {saveError && (
            <div className="p-3 bg-red-50 border border-red-200 rounded-lg">
              <p className="text-xs text-red-600">{saveError}</p>
              <p className="text-xs text-red-500 mt-1">请检查配置后重试</p>
            </div>
          )}

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                SMTP 服务器
              </label>
              <input
                type="text"
                title="SMTP服务器"
                value={config.smtpServer}
                onChange={(e) =>
                  setConfig({ ...config, smtpServer: e.target.value })
                }
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                SMTP 端口
              </label>
              <input
                type="text"
                title="SMTP端口"
                value={config.smtpPort}
                onChange={(e) =>
                  setConfig({ ...config, smtpPort: e.target.value })
                }
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                发件人邮箱
              </label>
              <input
                type="email"
                title="发件人邮箱"
                value={config.senderEmail}
                onChange={(e) =>
                  setConfig({ ...config, senderEmail: e.target.value })
                }
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                发件人名称
              </label>
              <input
                type="text"
                title="发件人名称"
                value={config.senderName}
                onChange={(e) =>
                  setConfig({ ...config, senderName: e.target.value })
                }
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                邮箱账号
              </label>
              <input
                type="email"
                title="邮箱账号"
                value={config.emailAccount}
                onChange={(e) =>
                  setConfig({ ...config, emailAccount: e.target.value })
                }
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-900 mb-2">
                授权密码
              </label>
              <input
                type="password"
                title="授权密码"
                value={config.password}
                onChange={(e) =>
                  setConfig({ ...config, password: e.target.value })
                }
                placeholder="••••••••••••"
                disabled={isSaving}
                className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-900 mb-2">
              加密方式
            </label>
            <select
              title="加密方式"
              value={config.encryption}
              onChange={(e) =>
                setConfig({ ...config, encryption: e.target.value })
              }
              disabled={isSaving}
              className="w-full px-4 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-gray-900"
            >
              <option value="SSL">SSL/TLS</option>
              <option value="TLS">STARTTLS</option>
              <option value="NONE">无加密</option>
            </select>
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

export default EmailConfigModal;
