import React, { useEffect } from "react";
import { createPortal } from "react-dom";
import { X, AlertTriangle, Info } from "lucide-react";
import { Button } from "./button";
import { Overlay } from "./overlay";

interface ModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  children: React.ReactNode;
}

export const Modal: React.FC<ModalProps> = ({
  isOpen,
  onClose,
  title,
  children,
}) => {
  useEffect(() => {
    const handleEscape = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };

    if (isOpen) {
      document.addEventListener("keydown", handleEscape);
      document.body.style.overflow = "hidden";
    }

    return () => {
      document.removeEventListener("keydown", handleEscape);
      document.body.style.overflow = "unset";
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return createPortal(
    <div className="fixed inset-0 z-[9999] overflow-y-auto">
      <div className="flex min-h-full items-center justify-center p-4">
        <div className="fixed inset-0 bg-black/50" onClick={onClose} />
        <div className="relative bg-white rounded-lg shadow-lg w-full max-w-md animate-in fade-in zoom-in duration-200">
          <div className="flex items-center justify-between px-6 py-4 border-b">
            <h3 className="text-lg font-semibold">{title}</h3>
            <Button variant="ghost" size="icon" onClick={onClose}>
              <X className="w-4 h-4" />
            </Button>
          </div>
          <div className="p-6">{children}</div>
        </div>
      </div>
    </div>,
    document.body,
  );
};

/** 确认弹窗，样式与 funagent-admin ConfirmModal 一致 */
export interface ConfirmModalProps {
  isOpen: boolean;
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
  onConfirm: () => void;
  onCancel: () => void;
  type?: "warning" | "danger" | "info";
  confirmLoading?: boolean;
  confirmError?: string | null;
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
}) => {
  if (!isOpen) return null;

  const getIconColor = () => {
    switch (type) {
      case "danger":
        return "text-red-600";
      case "warning":
        return "text-orange-600";
      case "info":
        return "text-blue-600";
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
      case "info":
        return "bg-blue-600 hover:bg-blue-700 text-white";
      default:
        return "bg-gray-900 hover:bg-gray-800 text-white";
    }
  };

  const IconComponent = type === "info" ? Info : AlertTriangle;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <Overlay visible={isOpen} onClick={onCancel} />
      <div className="absolute top-1/2 left-1/2 w-full max-w-md -translate-x-1/2 -translate-y-1/2">
        <div className="rounded-lg bg-white shadow-xl">
          <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
            <div className="flex items-center space-x-3">
              <IconComponent className={`h-5 w-5 ${getIconColor()}`} />
              <h3 className="text-lg font-semibold text-gray-900">{title}</h3>
            </div>
            <button
              type="button"
              onClick={onCancel}
              className="text-gray-400 transition-colors hover:text-gray-600"
              aria-label="关闭"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
          <div className="px-6 py-4">
            <p className="whitespace-pre-line text-sm text-gray-600">
              {message}
            </p>
            {confirmError && (
              <p className="mt-2 text-sm text-red-600">{confirmError}</p>
            )}
          </div>
          <div className="flex items-center justify-end space-x-3 border-t border-gray-200 bg-gray-50 px-6 py-4">
            {cancelText && (
              <Button
                variant="outline"
                onClick={onCancel}
                disabled={confirmLoading}
              >
                {cancelText}
              </Button>
            )}
            <button
              type="button"
              onClick={onConfirm}
              disabled={confirmLoading}
              className={`rounded-lg px-4 py-2 text-sm font-medium transition-colors disabled:opacity-50 ${getConfirmButtonClass()}`}
            >
              {confirmLoading ? "处理中..." : confirmText}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
