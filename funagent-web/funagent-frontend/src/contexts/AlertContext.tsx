/**
 * funagent-frontend 公共方法：确认弹窗、成功提示、失败弹窗的统一入口。
 * 使用 AlertProvider 包裹应用后，通过 useAlert() 调用 showConfirm、showSuccess、showError、hideError。
 */

import React, {
  createContext,
  useCallback,
  useContext,
  useState,
} from "react";
import { createPortal } from "react-dom";
import { AlertCircle, ChevronDown, ChevronUp, Copy, X } from "lucide-react";
import { Button } from "../components/ui/button";
import { ConfirmModal } from "../components/ui/modal";
import { toast, Toaster } from "sonner";

/** 错误弹窗参数，与原有 ErrorModalOptions 兼容 */
export interface ErrorModalOptions {
  title?: string;
  message: string;
  errorCode?: string;
  requestId?: string;
  showRefresh?: boolean;
}

/** 确认弹窗参数 */
export interface ConfirmOptions {
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
  onConfirm: () => void | Promise<void>;
  onCancel: () => void;
  type?: "warning" | "danger" | "info";
  confirmLoading?: boolean;
  confirmError?: string | null;
}

interface ConfirmState extends ConfirmOptions {
  open: boolean;
}

interface SuccessState {
  message: string | null;
  visible: boolean;
}

interface ErrorState extends ErrorModalOptions {
  visible: boolean;
}

type AlertContextValue = {
  showConfirm: (options: ConfirmOptions) => void;
  updateConfirmState: (patch: { confirmLoading?: boolean; confirmError?: string | null }) => void;
  closeConfirm: () => void;
  showSuccess: (message: string) => void;
  showError: (opts: ErrorModalOptions) => void;
  hideError: () => void;
};

const AlertContext = createContext<AlertContextValue | null>(null);

const SUCCESS_AUTO_DISMISS_MS = 1000;

export function AlertProvider({ children }: { children: React.ReactNode }) {
  const [confirm, setConfirm] = useState<ConfirmState | null>(null);
  const [error, setError] = useState<ErrorState>({
    visible: false,
    title: "请求失败",
    message: "",
    showRefresh: true,
  });

  const closeConfirm = useCallback(() => {
    setConfirm(null);
  }, []);

  const showConfirm = useCallback((options: ConfirmOptions) => {
    setConfirm({
      ...options,
      open: true,
    });
  }, []);

  const updateConfirmState = useCallback(
    (patch: { confirmLoading?: boolean; confirmError?: string | null }) => {
      setConfirm((prev) =>
        prev ? { ...prev, ...patch } : null
      );
    },
    []
  );

  const showSuccess = useCallback((message: string) => {
    toast.success(message);
  }, []);

  const showError = useCallback((opts: ErrorModalOptions) => {
    setError({
      visible: true,
      title: opts.title ?? "请求失败",
      message: opts.message,
      errorCode: opts.errorCode,
      requestId: opts.requestId,
      showRefresh: opts.showRefresh ?? true,
    });
  }, []);

  const hideError = useCallback(() => {
    setError((prev) => (prev ? { ...prev, visible: false } : prev));
  }, []);

  const handleConfirmConfirm = useCallback(async () => {
    if (!confirm) return;
    try {
      await confirm.onConfirm();
      // Caller is responsible for calling closeConfirm() on success
    } catch {
      // Caller can use updateConfirmState({ confirmError }) to show error and keep modal open
    }
  }, [confirm]);

  const value: AlertContextValue = {
    showConfirm,
    updateConfirmState,
    closeConfirm,
    showSuccess,
    showError,
    hideError,
  };

  return (
    <AlertContext.Provider value={value}>
      {children}
      <Toaster position="top-center" richColors closeButton />
      {confirm?.open && (
        <ConfirmModal
          isOpen
          title={confirm.title}
          message={confirm.message}
          confirmText={confirm.confirmText}
          cancelText={confirm.cancelText}
          onConfirm={handleConfirmConfirm}
          onCancel={() => {
            confirm.onCancel();
            closeConfirm();
          }}
          type={confirm.type}
          confirmLoading={confirm.confirmLoading}
          confirmError={confirm.confirmError}
        />
      )}
      {error.visible &&
        createPortal(
          <ErrorModalView
            title={error.title ?? "请求失败"}
            message={error.message}
            errorCode={error.errorCode}
            requestId={error.requestId}
            showRefresh={error.showRefresh ?? true}
            onClose={hideError}
          />,
          document.body,
        )}
    </AlertContext.Provider>
  );
}

function ErrorModalView({
  title,
  message,
  errorCode,
  requestId,
  showRefresh,
  onClose,
}: {
  title: string;
  message: string;
  errorCode?: string;
  requestId?: string;
  showRefresh: boolean;
  onClose: () => void;
}) {
  const [detailsExpanded, setDetailsExpanded] = useState(true);
  const hasDetails = Boolean(errorCode || requestId);

  const handleCopyRequestId = () => {
    if (requestId) void navigator.clipboard.writeText(requestId);
  };

  const handleRefresh = () => {
    onClose();
    window.location.reload();
  };

  return (
    <div className="fixed inset-0 z-[10050] flex items-center justify-center">
      <div
        className="absolute inset-0 bg-black/50"
        onClick={onClose}
        aria-hidden
      />
      <div
        className="relative z-10 w-full max-w-2xl rounded-lg bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="error-modal-title"
      >
        <button
          type="button"
          onClick={onClose}
          className="absolute right-4 top-4 rounded p-1.5 text-gray-400 hover:bg-gray-100 hover:text-gray-600"
          aria-label="关闭"
        >
          <X className="h-5 w-5" />
        </button>
        <div className="flex items-start gap-4">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-red-100">
            <AlertCircle className="h-5 w-5 text-red-600" />
          </div>
          <div className="min-w-0 flex-1 pt-0.5">
            <h2
              id="error-modal-title"
              className="text-lg font-semibold text-gray-900"
            >
              {title}
            </h2>
            <p className="mt-2 text-sm text-gray-600">{message}</p>
            {hasDetails && (
              <div className="mt-4 rounded-lg border border-gray-200 bg-gray-50">
                <button
                  type="button"
                  onClick={() => setDetailsExpanded((e) => !e)}
                  className="flex w-full items-center justify-between px-3 py-2 text-left text-sm font-medium text-gray-700"
                >
                  <span>错误详情</span>
                  {detailsExpanded ? (
                    <ChevronUp className="h-4 w-4" />
                  ) : (
                    <ChevronDown className="h-4 w-4" />
                  )}
                </button>
                {detailsExpanded && (
                  <div className="space-y-2 border-t border-gray-200 px-3 pb-3 pt-2 text-xs text-gray-600">
                    {errorCode && (
                      <div>
                        <span className="font-medium text-gray-500">错误码：</span>
                        <span className="font-mono">{errorCode}</span>
                      </div>
                    )}
                    {requestId && (
                      <div className="flex items-center gap-2">
                        <span className="font-medium text-gray-500">请求 ID：</span>
                        <span className="min-w-0 flex-1 break-all font-mono">
                          {requestId}
                        </span>
                        <button
                          type="button"
                          onClick={handleCopyRequestId}
                          className="shrink-0 rounded p-1 hover:bg-gray-200"
                          title="复制"
                        >
                          <Copy className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    )}
                  </div>
                )}
              </div>
            )}
            <div className="mt-6 flex justify-end gap-3">
              {showRefresh && (
                <Button onClick={handleRefresh}>刷新页面</Button>
              )}
              <Button variant="outline" onClick={onClose}>
                关闭
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

/** 公共方法入口：获取 showConfirm、showSuccess、showError、hideError */
export function useAlert(): AlertContextValue {
  const ctx = useContext(AlertContext);
  if (!ctx) {
    throw new Error("useAlert must be used within AlertProvider");
  }
  return ctx;
}
