/**
 * 兼容层：useErrorModal 与 errorToModalOptions 委托给 AlertContext 公共方法。
 * 新代码请使用 useAlert().showError / useAlert().hideError。
 */

import { ApiError } from "../api/client";
import { useAlert } from "./AlertContext";

export interface ErrorModalOptions {
  title?: string;
  message: string;
  errorCode?: string;
  requestId?: string;
  showRefresh?: boolean;
}

interface ErrorModalState extends ErrorModalOptions {
  visible: boolean;
}

const initialState: ErrorModalState = {
  visible: false,
  title: "请求失败",
  message: "",
  showRefresh: true,
};

export type ErrorModalContextValue = {
  state: ErrorModalState;
  showError: (opts: ErrorModalOptions) => void;
  hideError: () => void;
};

/** 兼容别名：委托给 useAlert()，需在 AlertProvider 内使用 */
export function useErrorModal(): ErrorModalContextValue {
  const alert = useAlert();
  return {
    state: initialState,
    showError: alert.showError,
    hideError: alert.hideError,
  };
}

/** 将 catch 到的 error 转为弹窗参数，支持带 details（code/requestId）的 API 错误 */
export function errorToModalOptions(error: unknown): ErrorModalOptions | null {
  if (error instanceof ApiError && error.skipGlobalErrorModal) {
    return null;
  }
  const message = error instanceof Error ? error.message : String(error);
  const details = (error as { details?: { code?: string; requestId?: string } })
    .details;
  return {
    message,
    errorCode: details?.code,
    requestId: details?.requestId,
  };
}
