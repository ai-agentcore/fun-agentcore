import React from "react";
import { RefreshCw } from "lucide-react";
import { Button } from "../ui/button";

export const fieldClass =
  "w-full rounded-lg border border-gray-200 bg-white px-3 py-2 text-sm text-gray-900 outline-none focus:border-indigo-400 focus:ring-2 focus:ring-indigo-100 disabled:bg-gray-50 disabled:text-gray-500";
export const Field = ({
  label,
  hint,
  children,
}: {
  label: string;
  hint?: string;
  children: React.ReactNode;
}) => (
  <label className="block space-y-2 text-sm font-medium text-gray-800">
    <span>{label}</span>
    {children}
    {hint && (
      <span className="block text-xs font-normal text-gray-500">{hint}</span>
    )}
  </label>
);
export const knowledgeStatus: Record<string, string> = {
  Creating: "创建中",
  Active: "可用",
  CreateFailed: "创建失败",
  Deleting: "删除中",
  DeleteFailed: "删除失败",
  Deleted: "已删除",
  UPLOADING: "待上传",
  PENDING: "待处理",
  PROCESSING: "处理中",
  COMPLETED: "已完成",
  FAILED: "失败",
  DELETING: "删除中",
  DELETED: "已删除",
  RUNNING: "运行中",
  STOPPED: "已停止",
  PAUSED: "已暂停",
  STARTING_FAILED: "启动失败",
  RUNNING_FAILED: "运行失败",
  STARTING: "启动中",
  STOPPING: "暂停中",
  READY: "就绪",
};
export const Status = ({ value }: { value?: string }) => (
  <span
    className={`inline-flex rounded-full px-2.5 py-1 text-xs ${value === "Active" || value === "COMPLETED" || value === "RUNNING" ? "bg-emerald-50 text-emerald-700" : /Failed|FAILED/.test(value ?? "") ? "bg-red-50 text-red-700" : "bg-gray-100 text-gray-600"}`}
  >
    {value ? (knowledgeStatus[value] ?? value) : "—"}
  </span>
);
export const dateText = (value?: string) =>
  value ? new Date(value).toLocaleString("zh-CN") : "—";
export const LastError = ({
  value,
}: {
  value?: { code?: string; message?: string };
}) =>
  value && (
    <p className="mt-2 break-words text-sm text-red-600">
      {[value.code, value.message].filter(Boolean).join(": ")}
    </p>
  );
export const LoadState = ({
  loading,
  error,
  empty,
  children,
}: {
  loading: boolean;
  error?: string | null;
  empty?: string;
  children: React.ReactNode;
}) => {
  if (loading)
    return (
      <div className="flex justify-center gap-2 py-16 text-sm text-gray-500">
        <RefreshCw className="h-4 w-4 animate-spin" />
        加载中...
      </div>
    );
  if (error)
    return (
      <p
        role="alert"
        className="break-words py-10 text-center text-sm text-red-600"
      >
        {error}
      </p>
    );
  if (empty)
    return <p className="py-16 text-center text-sm text-gray-500">{empty}</p>;
  return <>{children}</>;
};
export const CursorPager = ({
  index,
  total,
  hasNext,
  loading,
  onPrevious,
  onNext,
}: {
  index: number;
  total?: number;
  hasNext: boolean;
  loading: boolean;
  onPrevious: () => void;
  onNext: () => void;
}) => (
  <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-4 text-sm text-gray-500">
    <span>
      第 {index + 1} 页{total !== undefined ? ` · 共 ${total} 项` : ""}
    </span>
    <div className="flex gap-2">
      <Button
        size="sm"
        variant="outline"
        disabled={!index || loading}
        onClick={onPrevious}
      >
        上一页
      </Button>
      <Button
        size="sm"
        variant="outline"
        disabled={!hasNext || loading}
        onClick={onNext}
      >
        下一页
      </Button>
    </div>
  </div>
);
