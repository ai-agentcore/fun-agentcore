import React from "react";
import { X, AlertTriangle } from "lucide-react";
import { Button } from "./button";

interface ConfirmModalProps {
  isOpen: boolean;
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
  onConfirm: () => void;
  onCancel: () => void;
  type?: "warning" | "danger" | "info";
  /** 确认按钮加载态，为 true 时按钮禁用并显示「处理中...」 */
  confirmLoading?: boolean;
  /** 确认失败时的错误信息，展示后用户可再次点击确认重试 */
  confirmError?: string | null;
  /** 可选的自定义内容，渲染在 message 下方 */
  children?: React.ReactNode;
}

export const ConfirmModal: React.FC<ConfirmModalProps> = ({
  isOpen,
  title,
  message,
  confirmText = "确定",
  cancelText = "取消",
  onConfirm,
  onCancel,
  type = "warning",
  confirmLoading = false,
  confirmError = null,
  children,
}) => {
  if (!isOpen) return null;

  const getIconColor = () => {
    switch (type) {
      case "danger":
        return "text-red-600";
      case "warning":
        return "text-orange-600";
      default:
        return "text-gray-600";
    }
  };

  const getConfirmButtonClass = () => {
    switch (type) {
      case "danger":
        return "bg-red-600 hover:bg-red-700 text-white";
      case "warning":
        return "bg-orange-600 hover:bg-orange-700 text-white";
      default:
        return "bg-gray-900 hover:bg-gray-800 text-white";
    }
  };

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div
        className="absolute inset-0 bg-black bg-opacity-50"
        onClick={onCancel}
      />

      <div className="absolute top-1/2 left-1/2 transform -translate-x-1/2 -translate-y-1/2 w-full max-w-md">
        <div className="bg-white rounded-lg shadow-xl">
          <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
            <div className="flex items-center space-x-3">
              <AlertTriangle className={`w-5 h-5 ${getIconColor()}`} />
              <h3 className="text-lg font-semibold text-gray-900">{title}</h3>
            </div>
            <button
              onClick={onCancel}
              className="text-gray-400 hover:text-gray-600 transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          <div className="px-6 py-4">
            <p className="text-sm text-gray-600 whitespace-pre-line">
              {message}
            </p>
            {children}
            {confirmError && (
              <p className="mt-2 text-sm text-red-600">{confirmError}</p>
            )}
          </div>

          <div className="flex items-center justify-end space-x-3 px-6 py-4 border-t border-gray-200 bg-gray-50">
            <Button
              variant="outline"
              onClick={onCancel}
              disabled={confirmLoading}
            >
              {cancelText}
            </Button>
            <button
              onClick={onConfirm}
              disabled={confirmLoading}
              className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors disabled:opacity-50 ${getConfirmButtonClass()}`}
            >
              {confirmLoading ? "处理中..." : confirmText}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
