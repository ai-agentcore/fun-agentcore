import React, { useState, useMemo, useEffect } from "react";
import { X } from "lucide-react";
import { Button } from "./ui/button";

const MODEL_PAGE_SIZE = 5;

/** 单条模型配置字段。 */
interface ModelInfoConfigItem {
  modelName?: string;
  [key: string]: unknown;
}

export interface DetailDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  description: string;
  category: string;
  type: "agent" | "tool" | "model" | "modelConnection" | "knowledge" | "memory";
  /** type="model" 或 type="modelConnection" 时展示关联模型。 */
  modelInfoConfigs?: unknown[];
  /** 传入时底部主按钮调用此方法并关闭抽屉，替代默认的 alert */
  onPrimaryAction?: () => void;
  /** 底部主按钮文案，默认「立即使用」 */
  primaryActionLabel?: string;
}

export const DetailDrawer: React.FC<DetailDrawerProps> = ({
  isOpen,
  onClose,
  title,
  description,
  category,
  type,
  modelInfoConfigs,
  onPrimaryAction,
  primaryActionLabel = "立即使用",
}) => {
  const isModelResource = type === "model" || type === "modelConnection";
  const [modelPage, setModelPage] = useState(1);
  const modelList = Array.isArray(modelInfoConfigs) ? modelInfoConfigs : [];
  const modelTotalPages = Math.max(
    1,
    Math.ceil(modelList.length / MODEL_PAGE_SIZE),
  );
  const modelPageList = useMemo(() => {
    const start = (modelPage - 1) * MODEL_PAGE_SIZE;
    return modelList.slice(start, start + MODEL_PAGE_SIZE);
  }, [modelList, modelPage]);

  useEffect(() => {
    if (isOpen) setModelPage(1);
  }, [isOpen]);

  if (!isOpen) return null;

  return (
    <>
      <div
        className="fixed inset-0 bg-black/20 z-40 transition-opacity"
        onClick={onClose}
      />
      <div
        className={`fixed right-0 top-0 bottom-0 w-[45%] bg-white shadow-2xl z-50 transform transition-transform duration-300 border-l border-gray-200 ${
          isOpen ? "translate-x-0" : "translate-x-full"
        }`}
      >
        <div className="h-full flex flex-col">
          <div className="flex items-center justify-between p-6 border-b">
            <h2 className="text-2xl font-bold">{title}</h2>
            <button
              onClick={onClose}
              className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          <div className="flex-1 overflow-y-auto p-6">
            <div className="space-y-6">
              <div>
                <h3 className="text-sm font-medium text-gray-500 mb-2">类型</h3>
                <p className="text-base">
                  {type === "agent"
                    ? "Agent"
                    : type === "tool"
                      ? "工具"
                      : type === "model"
                        ? "模型"
                        : type === "modelConnection"
                          ? "模型连接"
                          : type === "knowledge"
                            ? "知识库"
                            : "记忆"}
                </p>
              </div>

              {isModelResource ? (
                <div>
                  <h3 className="text-sm font-medium text-gray-500 mb-2">
                    模型类型
                  </h3>
                  <p className="text-base">{category || "—"}</p>
                </div>
              ) : (
                <div>
                  <h3 className="text-sm font-medium text-gray-500 mb-2">
                    分类 / 标签
                  </h3>
                  <p className="text-base">{category || "—"}</p>
                </div>
              )}

              <div>
                <h3 className="text-sm font-medium text-gray-500 mb-2">描述</h3>
                <p className="text-base text-gray-700 leading-relaxed">
                  {description}
                </p>
              </div>

              {isModelResource ? (
                <div>
                  <h3 className="text-sm font-medium text-gray-500 mb-2">
                    模型
                  </h3>
                  {modelList.length > 0 ? (
                    <>
                      <ul className="space-y-2 text-base text-gray-700">
                        {modelPageList.map((raw, idx) => {
                          const cfg = raw as ModelInfoConfigItem;
                          const displayName =
                            cfg.modelName != null
                              ? String(cfg.modelName)
                              : `模型 ${(modelPage - 1) * MODEL_PAGE_SIZE + idx + 1}`;
                          return (
                            <li
                              key={(modelPage - 1) * MODEL_PAGE_SIZE + idx}
                              className="rounded-lg border border-gray-100 px-3 py-2 bg-gray-50/50"
                            >
                              <p className="font-medium text-gray-900">
                                {displayName}
                              </p>
                            </li>
                          );
                        })}
                      </ul>
                      {modelTotalPages > 1 &&
                        (() => {
                          const maxVisible = 5;
                          let start = Math.max(
                            1,
                            modelPage - Math.floor(maxVisible / 2),
                          );
                          let end = Math.min(
                            modelTotalPages,
                            start + maxVisible - 1,
                          );
                          if (end - start + 1 < maxVisible)
                            start = Math.max(1, end - maxVisible + 1);
                          const pages: (number | "ellipsis")[] = [];
                          if (start > 1) {
                            pages.push(1);
                            if (start > 2) pages.push("ellipsis");
                          }
                          for (let i = start; i <= end; i++) pages.push(i);
                          if (end < modelTotalPages) {
                            if (end < modelTotalPages - 1)
                              pages.push("ellipsis");
                            pages.push(modelTotalPages);
                          }
                          return (
                            <div className="flex items-center gap-2 flex-wrap mt-4">
                              <span className="text-sm text-muted-foreground mr-2">
                                共 {modelTotalPages} 页，共 {modelList.length}{" "}
                                条，每页 {MODEL_PAGE_SIZE} 条
                              </span>
                              <div className="flex items-center gap-1">
                                <Button
                                  variant="outline"
                                  size="sm"
                                  className="min-w-8 h-8 p-0"
                                  disabled={modelPage <= 1}
                                  onClick={() => setModelPage((p) => p - 1)}
                                >
                                  上一页
                                </Button>
                                {pages.map((p, i) =>
                                  p === "ellipsis" ? (
                                    <span
                                      key={`e-${i}`}
                                      className="px-1 text-muted-foreground"
                                    >
                                      …
                                    </span>
                                  ) : (
                                    <Button
                                      key={p}
                                      variant={
                                        p === modelPage ? "default" : "outline"
                                      }
                                      size="sm"
                                      className="min-w-8 h-8 p-0"
                                      onClick={() => setModelPage(p)}
                                    >
                                      {p}
                                    </Button>
                                  ),
                                )}
                                <Button
                                  variant="outline"
                                  size="sm"
                                  className="min-w-8 h-8 p-0"
                                  disabled={modelPage >= modelTotalPages}
                                  onClick={() => setModelPage((p) => p + 1)}
                                >
                                  下一页
                                </Button>
                              </div>
                            </div>
                          );
                        })()}
                    </>
                  ) : (
                    <p className="text-sm text-muted-foreground">
                      暂无模型配置信息
                    </p>
                  )}
                </div>
              ) : (
                <div>
                  <h3 className="text-sm font-medium text-gray-500 mb-2">
                    功能特性
                  </h3>
                  <ul className="space-y-2 text-base text-gray-700">
                    <li className="flex items-start">
                      <span className="mr-2">•</span>
                      <span>支持多种场景应用</span>
                    </li>
                    <li className="flex items-start">
                      <span className="mr-2">•</span>
                      <span>高性能处理能力</span>
                    </li>
                    <li className="flex items-start">
                      <span className="mr-2">•</span>
                      <span>易于集成和使用</span>
                    </li>
                    <li className="flex items-start">
                      <span className="mr-2">•</span>
                      <span>持续更新和优化</span>
                    </li>
                  </ul>
                </div>
              )}

              <div>
                <h3 className="text-sm font-medium text-gray-500 mb-2">
                  使用说明
                </h3>
                <p className="text-base text-gray-700 leading-relaxed">
                  {type === "knowledge"
                    ? "在「知识库」页面可管理文档与检索配置；点击「立即使用」前往知识库管理。"
                    : type === "memory"
                      ? "在「记忆」页面可管理长期记忆；点击「立即使用」前往记忆管理。"
                      : `点击「${primaryActionLabel}」按钮即可开始使用该${
                          type === "agent"
                            ? "Agent"
                            : type === "tool"
                              ? "工具"
                              : type === "modelConnection"
                                ? "模型连接"
                                : "模型"
                        }。系统会自动为您配置相关环境和参数。`}
                </p>
              </div>
            </div>
          </div>

          <div className="p-6 border-t bg-gray-50">
            <button
              type="button"
              onClick={() => {
                if (onPrimaryAction) {
                  onPrimaryAction();
                  onClose();
                  return;
                }
                alert(`开始使用 ${title}`);
                onClose();
              }}
              className="w-full px-6 py-3 bg-black text-white rounded-lg hover:bg-gray-800 font-medium transition-colors"
            >
              {primaryActionLabel}
            </button>
          </div>
        </div>
      </div>
    </>
  );
};
