import React from "react";
import { X, Copy } from "lucide-react";
import { useAlert } from "../contexts/AlertContext";

interface IntegrationExampleModalProps {
  isOpen: boolean;
  onClose: () => void;
  curlExample: string;
}

export const IntegrationExampleModal: React.FC<
  IntegrationExampleModalProps
> = ({ isOpen, onClose, curlExample }) => {
  const { showSuccess, showError } = useAlert();
  if (!isOpen) return null;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(curlExample);
      showSuccess("已复制集成示例");
    } catch {
      showError({ message: "复制失败，请手动复制示例" });
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="integration-example-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
    >
      <div className="bg-white rounded-xl w-full max-w-3xl max-h-[85vh] flex flex-col shadow-2xl mx-4">
        <div className="flex items-center justify-between px-6 py-4 border-b">
          <h2
            id="integration-example-title"
            className="text-lg font-semibold text-gray-900"
          >
            集成示例
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
            aria-label="关闭集成示例"
          >
            <X className="w-5 h-5 text-gray-600" />
          </button>
        </div>
        <div className="flex-1 overflow-y-auto p-6">
          <p className="text-sm text-gray-600 mb-3">
            使用 AG-UI 接口进行流式对话。每次请求使用新的
            runId，继续同一会话时沿用 threadId；如需鉴权，请补充相应请求头。
          </p>
          <div className="relative bg-gray-900 rounded-lg p-4">
            <pre className="text-gray-100 text-xs sm:text-sm overflow-x-auto whitespace-pre-wrap break-all pr-10">
              <code>{curlExample}</code>
            </pre>
            <button
              type="button"
              onClick={() => void handleCopy()}
              className="absolute top-2 right-2 p-2 rounded-lg text-gray-400 hover:text-white hover:bg-white/10 transition-colors"
              title="复制"
              aria-label="复制集成示例"
            >
              <Copy className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
