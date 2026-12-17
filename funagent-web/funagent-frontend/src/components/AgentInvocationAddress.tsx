import React from "react";
import { Copy, Loader2 } from "lucide-react";
import { useAlert } from "../contexts/AlertContext";

export const AgentInvocationAddress: React.FC<{
  url?: string;
  loading: boolean;
  error?: string;
  onRetry: () => void;
}> = ({ url, loading, error, onRetry }) => {
  const { showSuccess, showError } = useAlert();

  const copy = async () => {
    if (!url) return;
    try {
      await navigator.clipboard.writeText(url);
      showSuccess("已复制");
    } catch {
      showError({ message: "复制失败，请手动复制地址" });
    }
  };

  return (
    <div
      aria-label="调用地址"
      className="shrink-0 flex items-center gap-2 px-4 py-2 border-b border-gray-200 bg-gray-50/80 text-xs text-gray-600 min-h-9"
    >
      <span className="shrink-0 text-muted-foreground">公网:</span>
      {loading ? (
        <>
          <Loader2 className="w-3.5 h-3.5 animate-spin shrink-0 text-muted-foreground" />
          <span className="text-muted-foreground">加载中…</span>
        </>
      ) : error ? (
        <>
          <span className="flex-1 min-w-0 truncate text-red-600" title={error}>
            调用地址加载失败
          </span>
          <button
            type="button"
            className="shrink-0 text-gray-700 hover:text-primary"
            onClick={onRetry}
          >
            重试
          </button>
        </>
      ) : url ? (
        <>
          <a
            href={url}
            target="_blank"
            rel="noopener noreferrer"
            className="flex-1 min-w-0 truncate text-gray-700 hover:text-primary"
            title={url}
          >
            {url}
          </a>
          <button
            type="button"
            className="p-1 hover:bg-gray-200 rounded shrink-0"
            title="复制地址"
            aria-label="复制地址"
            onClick={() => void copy()}
          >
            <Copy className="w-3.5 h-3.5 text-muted-foreground" />
          </button>
        </>
      ) : (
        <span className="flex-1 min-w-0 truncate text-muted-foreground">
          暂无公网地址
        </span>
      )}
    </div>
  );
};
