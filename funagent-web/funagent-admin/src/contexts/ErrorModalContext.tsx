import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
} from "react";
import {
  AlertCircle,
  ChevronDown,
  ChevronUp,
  Copy,
  Info,
  X,
} from "lucide-react";
import { Button } from "../components/ui/button";

export interface ErrorModalOptions {
  title?: string;
  message: string;
  errorCode?: string;
  requestId?: string;
  showRefresh?: boolean;
  /** info：中性提示（非请求失败） */
  variant?: "error" | "info";
}

interface ErrorModalState extends ErrorModalOptions {
  visible: boolean;
}

type ErrorModalContextValue = {
  state: ErrorModalState;
  showError: (opts: ErrorModalOptions) => void;
  hideError: () => void;
};

const initialState: ErrorModalState = {
  visible: false,
  title: "请求失败",
  message: "",
  showRefresh: true,
};

const ErrorModalContext = createContext<ErrorModalContextValue | null>(null);

export function ErrorModalProvider({
  children,
}: {
  children: React.ReactNode;
}) {
  const [state, setState] = useState<ErrorModalState>(initialState);

  const showError = useCallback((opts: ErrorModalOptions) => {
    const variant = opts.variant ?? "error";
    setState({
      visible: true,
      title: opts.title ?? (variant === "info" ? "提示" : "请求失败"),
      message: opts.message,
      errorCode: opts.errorCode,
      requestId: opts.requestId,
      showRefresh: opts.showRefresh ?? (variant === "info" ? false : true),
      variant,
    });
  }, []);

  const hideError = useCallback(() => {
    setState(initialState);
  }, []);

  return (
    <ErrorModalContext.Provider value={{ state, showError, hideError }}>
      {children}
      <ErrorModal />
    </ErrorModalContext.Provider>
  );
}

function ErrorModal() {
  const ctx = useContext(ErrorModalContext);
  const [detailsExpanded, setDetailsExpanded] = useState(true);
  const dialogRef = useRef<HTMLDialogElement>(null);

  const visible = ctx?.state.visible ?? false;

  useEffect(() => {
    const el = dialogRef.current;
    if (!el) return;
    if (visible) {
      if (!el.open) el.showModal();
    } else {
      el.close();
    }
  }, [visible]);

  if (!ctx) return null;

  const { state, hideError } = ctx;
  const hasDetails = Boolean(state.errorCode || state.requestId);
  const isInfo = state.variant === "info";

  const handleCopyRequestId = () => {
    if (state.requestId) {
      void navigator.clipboard.writeText(state.requestId);
    }
  };

  const handleRefresh = () => {
    hideError();
    window.location.reload();
  };

  // Native <dialog> does not close on backdrop click by default; wire it
  // up by detecting clicks outside the inner content box.
  const handleBackdropClick = (e: React.MouseEvent<HTMLDialogElement>) => {
    if (e.target === dialogRef.current) {
      hideError();
    }
  };

  return (
    <dialog
      ref={dialogRef}
      className="m-0 mx-auto my-auto max-w-2xl rounded-lg bg-transparent p-0 backdrop:bg-black/50"
      onClose={hideError}
      onClick={handleBackdropClick}
      aria-labelledby="error-modal-title"
    >
      {visible && (
        <div
          className="w-full rounded-lg bg-white p-6 shadow-xl"
          onClick={(e) => e.stopPropagation()}
          role="document"
        >
          <button
            type="button"
            onClick={hideError}
            className="absolute right-4 top-4 rounded p-1.5 text-gray-400 hover:bg-gray-100 hover:text-gray-600"
            aria-label="关闭"
          >
            <X className="h-5 w-5" />
          </button>

          <div className="flex items-start gap-4">
            <div
              className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full ${
                isInfo ? "bg-amber-100" : "bg-red-100"
              }`}
            >
              {isInfo ? (
                <Info className="h-5 w-5 text-amber-700" />
              ) : (
                <AlertCircle className="h-5 w-5 text-red-600" />
              )}
            </div>
            <div className="min-w-0 flex-1 pt-0.5">
              <h2
                id="error-modal-title"
                className="text-lg font-semibold text-gray-900"
              >
                {state.title}
              </h2>
              <p className="mt-2 text-sm text-gray-600">{state.message}</p>

              {hasDetails && (
                <div className="mt-4 rounded-lg border border-gray-200 bg-gray-50">
                  <button
                    type="button"
                    onClick={() => setDetailsExpanded((e) => !e)}
                    className="flex w-full items-center justify-between px-3 py-2 text-left text-sm font-medium text-gray-700"
                  >
                    <span>{isInfo ? "详情" : "错误详情"}</span>
                    {detailsExpanded ? (
                      <ChevronUp className="h-4 w-4" />
                    ) : (
                      <ChevronDown className="h-4 w-4" />
                    )}
                  </button>
                  {detailsExpanded && (
                    <div className="space-y-2 border-t border-gray-200 px-3 pb-3 pt-2 text-xs text-gray-600">
                      {state.errorCode && (
                        <div>
                          <span className="font-medium text-gray-500">
                            错误码：
                          </span>
                          <span className="font-mono">{state.errorCode}</span>
                        </div>
                      )}
                      {state.requestId && (
                        <div className="flex items-center gap-2">
                          <span className="font-medium text-gray-500">
                            请求 ID：
                          </span>
                          <span className="min-w-0 flex-1 break-all font-mono">
                            {state.requestId}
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
                {state.showRefresh && (
                  <Button onClick={handleRefresh}>刷新页面</Button>
                )}
                <Button variant="outline" onClick={hideError}>
                  关闭
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </dialog>
  );
}

export function useErrorModal(): ErrorModalContextValue {
  const ctx = useContext(ErrorModalContext);
  if (!ctx) {
    throw new Error("useErrorModal must be used within ErrorModalProvider");
  }
  return ctx;
}

/** 将 catch 到的 error 转为弹窗参数，支持 PermissionServiceError 的 details */
export function errorToModalOptions(error: unknown): ErrorModalOptions {
  const message = error instanceof Error ? error.message : String(error);
  const details = (error as { details?: { code?: string; requestId?: string } })
    .details;
  return {
    message,
    errorCode: details?.code,
    requestId: details?.requestId,
  };
}
