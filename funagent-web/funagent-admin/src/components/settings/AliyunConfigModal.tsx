import React, { useEffect, useState } from "react";
import { X, Key } from "lucide-react";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import {
  AliyunConfig,
  UpdateAliyunConfigPayload,
} from "../../services/settings";

interface AliyunConfigModalProps {
  isOpen: boolean;
  onClose: () => void;
  isSaving: boolean;
  saveError: string | null;
  initialValue: AliyunConfig;
  onSave: (config: UpdateAliyunConfigPayload) => Promise<void>;
}

const AliyunConfigModal: React.FC<AliyunConfigModalProps> = ({
  isOpen,
  onClose,
  isSaving,
  saveError,
  initialValue,
  onSave,
}) => {
  const toStarMask = (maskedSecret: string): string =>
    maskedSecret ? "*".repeat(maskedSecret.length) : "";

  const initialSecretMask = toStarMask(initialValue.accessKeySecretMasked);
  const [formData, setFormData] = useState<UpdateAliyunConfigPayload>({
    accessKeyId: initialValue.accessKeyId,
    accessKeySecret: initialSecretMask,
  });
  const [localError, setLocalError] = useState<string | null>(null);

  useEffect(() => {
    if (isOpen) {
      setFormData({
        accessKeyId: initialValue.accessKeyId,
        accessKeySecret: toStarMask(initialValue.accessKeySecretMasked),
      });
      setLocalError(null);
    }
  }, [isOpen, initialValue]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (
      initialSecretMask &&
      formData.accessKeySecret.trim() === initialSecretMask
    ) {
      setLocalError("出于安全考虑，请重新输入 AccessKey Secret 后再保存");
      return;
    }

    try {
      await onSave(formData);
      onClose();
    } catch (_error) {
      // error message is rendered by saveError prop
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div
        className="absolute inset-0 bg-black bg-opacity-50"
        onClick={onClose}
      />

      <div className="absolute left-1/2 top-1/2 transform -translate-x-1/2 -translate-y-1/2 w-[500px] bg-white rounded-lg shadow-xl">
        <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
          <h3 className="text-lg font-semibold text-gray-900">
            阿里云 AK/SK 配置
          </h3>
          <Button variant="ghost" size="sm" onClick={onClose}>
            <X className="w-4 h-4" />
          </Button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="px-6 py-6 space-y-4">
            {(saveError || localError) && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg">
                <p className="text-xs text-red-600">{localError || saveError}</p>
                <p className="text-xs text-red-500 mt-1">请检查后重试</p>
              </div>
            )}

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                阿里云账号 UID
              </label>
              <p className="min-h-10 flex items-center text-sm text-gray-900 px-3 py-2 bg-gray-100 rounded-lg border border-gray-200 font-mono">
                {initialValue.aliyunUid?.trim()
                  ? initialValue.aliyunUid
                  : "未配置（保存访问密钥后将显示）"}
              </p>
            </div>

            <div className="p-4 bg-gray-50 border border-gray-200 rounded-lg">
              <div className="flex items-start space-x-3">
                <Key className="w-5 h-5 mt-0.5 shrink-0 text-[#1E3A8A] opacity-70" />
                <div className="flex-1 font-['PingFang_SC',sans-serif] text-[13px] leading-5 text-[#1E3A8A] opacity-70">
                  <p className="mb-2 font-medium">安全提示</p>
                  <ul className="space-y-1">
                    <li>• AccessKey 用于调用阿里云 API，请妥善保管</li>
                    <li>• 建议使用 RAM 用户的 AccessKey，避免使用主账号</li>
                    <li>• 定期更换 AccessKey，降低安全风险</li>
                    <li>
                      • 请为该凭证配置 AgentCore 及已启用依赖服务所需的最小权限
                    </li>
                  </ul>
                </div>
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                AccessKey ID <span className="text-red-500">*</span>
              </label>
              <Input
                className="h-10"
                value={formData.accessKeyId}
                onChange={(e) =>
                  setFormData({ ...formData, accessKeyId: e.target.value })
                }
                placeholder="请输入 AccessKey ID"
                disabled={isSaving}
                required
              />
              <p className="text-xs text-gray-500 mt-1">以 LTAI 开头的字符串</p>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                AccessKey Secret <span className="text-red-500">*</span>
              </label>
              <Input
                className="h-10"
                type="password"
                value={formData.accessKeySecret}
                onChange={(e) => {
                  setFormData({ ...formData, accessKeySecret: e.target.value });
                  if (localError) {
                    setLocalError(null);
                  }
                }}
                placeholder="请输入 AccessKey Secret"
                disabled={isSaving}
                required
              />
              <p className="text-xs text-gray-500 mt-1">
                32 位字符串，创建后仅显示一次
              </p>
            </div>
          </div>

          <div className="border-t border-gray-200 px-6 py-4 flex items-center justify-end space-x-3">
            <Button type="button" variant="outline" onClick={onClose}>
              取消
            </Button>
            <Button type="submit" disabled={isSaving}>
              {isSaving ? "保存中..." : "保存配置"}
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default AliyunConfigModal;
