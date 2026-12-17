import React, { useState } from "react";
import {
  X,
  Upload,
  FileText,
  AlertCircle,
  CheckCircle,
  Download,
} from "lucide-react";
import {
  enqueueCsvUserImportAsync,
  waitForBackgroundTaskTerminal,
} from "../../services/user";
import { PermissionServiceError } from "../../services/permission";
import { toast } from "sonner";

const CSV_TEMPLATE =
  "用户名,邮箱地址,用户组名称\n" +
  "张三,zhangsan@example.com,业务团队A\n" +
  "李四,lisi@example.com,业务团队B";

interface BatchImportModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

const BatchImportModal: React.FC<BatchImportModalProps> = ({
  isOpen,
  onClose,
  onSuccess,
}) => {
  const [activeTab, setActiveTab] = useState<"upload" | "paste">("upload");
  const [csvContent, setCsvContent] = useState("");
  const [fileName, setFileName] = useState("");
  const [importResult, setImportResult] = useState<{
    total: number;
    failedCount: number;
    failedUsers: Array<{ username?: string; email?: string; reason?: string }>;
  } | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [taskProgressLabel, setTaskProgressLabel] = useState("");

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setFileName(file.name);
      setSelectedFile(file);
      const reader = new FileReader();
      reader.onload = (event) => {
        const content = event.target?.result as string;
        setCsvContent(content);
      };
      reader.readAsText(file);
    }
  };

  const handlePaste = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    setCsvContent(e.target.value);
  };

  const handleImport = async () => {
    if (!csvContent.trim()) {
      toast.error("请先上传文件或粘贴内容");
      return;
    }
    try {
      setIsSubmitting(true);
      setErrorMessage("");
      setImportResult(null);
      setTaskProgressLabel("");
      const fileToSend =
        activeTab === "upload" && selectedFile
          ? selectedFile
          : new File([csvContent], fileName || "import.csv", {
              type: "text/csv;charset=utf-8",
            });
      const taskId = await enqueueCsvUserImportAsync(fileToSend);
      setTaskProgressLabel(`任务已提交（${taskId.slice(0, 8)}…）`);
      const finalTask = await waitForBackgroundTaskTerminal(
        taskId,
        5_000,
        3_600_000,
        (task) => {
          setTaskProgressLabel(
            `${task.progress ?? 0}%${task.message ? ` · ${task.message}` : ""}`,
          );
        },
      );
      if (finalTask.status === "FAILED") {
        const message = finalTask.message || "导入失败";
        setErrorMessage(message);
        toast.error(message);
        return;
      }
      if (finalTask.status === "CANCELLED") {
        toast.info("导入任务已取消");
        return;
      }
      if (typeof finalTask.totalRows !== "number") {
        throw new Error("导入任务缺少统计结果，请刷新用户列表核对");
      }
      const failedUsers = finalTask.failedUsers ?? [];
      setImportResult({
        total: finalTask.totalRows,
        failedCount: failedUsers.length,
        failedUsers,
      });
      onSuccess();
    } catch (error) {
      const message =
        error instanceof PermissionServiceError
          ? error.message
          : error instanceof Error
            ? error.message
            : "导入失败，请重试";
      setErrorMessage(message);
      toast.error(message);
    } finally {
      setIsSubmitting(false);
      setTaskProgressLabel("");
    }
  };

  const handleDownloadTemplate = () => {
    const blob = new Blob([CSV_TEMPLATE], { type: "text/csv;charset=utf-8;" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = "用户导入模板.csv";
    link.click();
  };

  const handleReset = () => {
    setCsvContent("");
    setFileName("");
    setSelectedFile(null);
    setImportResult(null);
    setTaskProgressLabel("");
  };

  if (!isOpen) return null;

  const outlineBtnClass =
    "inline-flex shrink-0 items-center justify-center gap-2 rounded-lg border border-[#E3E4E6] bg-white px-4 py-2 text-[14px] font-medium leading-5 text-[#151517] transition-colors hover:bg-gray-50 disabled:pointer-events-none disabled:opacity-50";
  const primaryBtnClass =
    "inline-flex shrink-0 items-center justify-center gap-2 rounded-lg bg-[#171717] px-4 py-2 text-[14px] font-medium leading-5 text-[#FAFAFA] transition-colors hover:bg-[#2a2a2a] disabled:pointer-events-none disabled:opacity-50";

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div
        className="absolute inset-0 bg-black bg-opacity-50"
        onClick={onClose}
      />

      <div
        className="absolute left-1/2 top-1/2 flex max-h-[90vh] w-[min(752px,calc(100vw-32px))] -translate-x-1/2 -translate-y-1/2 flex-col overflow-hidden"
        style={{
          background: "#FFFFFF",
          border: "1px solid #E3E4E6",
          borderRadius: 16,
          boxShadow:
            "0px 10px 15px -3px rgba(0,0,0,0.1), 0px 4px 6px -4px rgba(0,0,0,0.1)",
          padding: 24,
          gap: 16,
          position: "relative",
        }}
      >
        <div className="flex shrink-0 flex-col gap-1.5 pb-2 pr-10">
          <span
            style={{
              color: "#0A0A0B",
              fontSize: 18,
              fontFamily: "'PingFang SC', sans-serif",
              fontWeight: 500,
              lineHeight: "28px",
            }}
          >
            批量导入用户
          </span>
        </div>

        <button
          type="button"
          onClick={onClose}
          className="absolute right-4 top-4 flex h-8 w-8 items-center justify-center rounded-md text-[#151517] hover:bg-black/5"
          aria-label="关闭"
        >
          <X className="h-4 w-4" strokeWidth={2} />
        </button>

        <div className="flex min-h-0 flex-1 flex-col gap-4 overflow-y-auto">
          <div
            className="flex shrink-0 flex-col gap-3 overflow-hidden rounded-lg border border-[rgba(29,78,216,0.3)] p-4"
            style={{
              background: "linear-gradient(270deg, #EFF6FF 0%, #F1F4F9 100%)",
            }}
          >
            <div className="flex flex-col gap-1">
              <span
                style={{
                  alignSelf: "stretch",
                  color: "#1E3A8A",
                  fontSize: 13,
                  fontFamily:
                    "SF Pro, -apple-system, BlinkMacSystemFont, sans-serif",
                  fontWeight: 510,
                  lineHeight: "20px",
                  overflow: "hidden",
                  textOverflow: "ellipsis",
                  whiteSpace: "nowrap",
                }}
              >
                导入格式说明
              </span>
              <p
                style={{
                  alignSelf: "stretch",
                  flexShrink: 0,
                  color: "#1E3A8A",
                  fontSize: 13,
                  fontFamily: "'PingFang SC', sans-serif",
                  lineHeight: "20px",
                  opacity: 0.7,
                  margin: 0,
                }}
              >
                · 每行一个用户，首行为表头：用户名,邮箱地址,用户组名称
                <br />
                · 可选增加“初始密码”列；留空时使用邮箱作为初始密码
                <br />
                ·
                用户组按名称复用，不存在时自动创建；新建组的工作空间权限由管理员另行配置
                <br />
                · 兼容英文表头
                username,email,userGroupId,initialPassword；userGroupId
                必须已存在
                <br />
                · 不支持工作空间列，授权与配额在用户组或用户管理中配置
                <br />· 由服务端统一校验，异步导入后显示成功数量和逐项失败原因
              </p>
            </div>
            <button
              type="button"
              onClick={handleDownloadTemplate}
              className="inline-flex shrink-0 items-center gap-2 self-start rounded-lg border border-[#E3E4E6] bg-white px-4 py-2 text-[14px] font-medium leading-5 text-[#151517] hover:bg-gray-50"
              style={{
                fontFamily: "Geist, ui-sans-serif, system-ui, sans-serif",
              }}
            >
              <Download className="h-4 w-4 shrink-0" strokeWidth={2} />
              下载模板文件
            </button>
          </div>

          <div className="flex shrink-0 flex-col gap-2">
            <div className="flex shrink-0 items-center gap-6 pt-2">
              <button
                type="button"
                onClick={() => setActiveTab("upload")}
                className="flex items-center gap-2"
              >
                <span
                  className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-full ${
                    activeTab === "upload"
                      ? "bg-gradient-to-r from-[#0033CC] to-[#7074FF]"
                      : "border border-[#A3A3A5] bg-white"
                  }`}
                  aria-hidden
                >
                  {activeTab === "upload" && (
                    <Upload
                      className="h-2.5 w-2.5 text-white"
                      strokeWidth={2.5}
                    />
                  )}
                </span>
                <span
                  style={{
                    color: "#151517",
                    fontSize: 14,
                    fontFamily: "'PingFang SC', sans-serif",
                    fontWeight: 500,
                    lineHeight: "22px",
                  }}
                >
                  上传文件
                </span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab("paste")}
                className="flex items-center gap-2"
              >
                <span
                  className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-full ${
                    activeTab === "paste"
                      ? "bg-gradient-to-r from-[#0033CC] to-[#7074FF]"
                      : "border border-[#A3A3A5] bg-white"
                  }`}
                  aria-hidden
                >
                  {activeTab === "paste" && (
                    <FileText
                      className="h-2.5 w-2.5 text-white"
                      strokeWidth={2.5}
                    />
                  )}
                </span>
                <span
                  style={{
                    color: "#151517",
                    fontSize: 14,
                    fontFamily: "'PingFang SC', sans-serif",
                    fontWeight: 500,
                    lineHeight: "22px",
                  }}
                >
                  粘贴内容
                </span>
              </button>
            </div>
          </div>

          {activeTab === "upload" && (
            <div>
              <label className="block cursor-pointer">
                <div
                  className="flex flex-col items-center gap-4 overflow-hidden rounded-lg border border-dashed border-[#E3E4E6] px-6 py-4 transition-colors hover:border-[#A3A3A5]"
                  style={{ paddingTop: 16, paddingBottom: 16 }}
                >
                  <div className="flex flex-col items-center gap-4 pt-3">
                    <div className="flex h-12 w-12 flex-none items-center justify-center rounded-xl bg-[#F3F3F5] p-2.5">
                      <Upload
                        className="h-5 w-5 text-[#151517]"
                        strokeWidth={2}
                      />
                    </div>
                    <div className="flex flex-col items-center text-center">
                      <p
                        className="mb-0"
                        style={{
                          color: "#A3A3A5",
                          fontSize: 12,
                          fontFamily: "'PingFang SC', sans-serif",
                          lineHeight: "18px",
                        }}
                      >
                        点击选择文件或拖拽文件到此处
                      </p>
                      <p
                        style={{
                          color: "#A3A3A5",
                          fontSize: 12,
                          fontFamily: "'PingFang SC', sans-serif",
                          lineHeight: "18px",
                        }}
                      >
                        支持 .csv 格式文件
                      </p>
                    </div>
                  </div>
                  <input
                    type="file"
                    accept=".csv"
                    onChange={handleFileUpload}
                    className="hidden"
                  />
                </div>
              </label>
              {fileName && (
                <div className="mt-3 flex items-center gap-2 text-[13px]">
                  <FileText className="h-4 w-4 shrink-0 text-[#151517]" />
                  <span
                    style={{
                      color: "#151517",
                      fontFamily: "'PingFang SC', sans-serif",
                      fontWeight: 500,
                      lineHeight: "20px",
                    }}
                  >
                    已选择: {fileName}
                  </span>
                </div>
              )}
            </div>
          )}

          {activeTab === "paste" && (
            <div>
              <label
                className="mb-2 block text-[13px] font-medium leading-[13px] text-[#151517]"
                style={{ fontFamily: "'PingFang SC', sans-serif" }}
              >
                粘贴 CSV 内容
              </label>
              <textarea
                value={csvContent}
                onChange={handlePaste}
                placeholder={CSV_TEMPLATE}
                className="min-h-[200px] w-full rounded-lg border border-[#E3E4E6] px-3 py-2 font-mono text-sm focus:outline-none focus:ring-2 focus:ring-[#171717]/20"
              />
              <p
                className="mt-2 text-xs"
                style={{
                  color: "#747476",
                  fontFamily: "'PingFang SC', sans-serif",
                  lineHeight: "18px",
                }}
              >
                每行一个用户，字段之间用逗号分隔
              </p>
            </div>
          )}

          {taskProgressLabel && (
            <div className="rounded-lg border border-[rgba(29,78,216,0.3)] bg-[#EFF6FF] px-3 py-2 text-xs text-[#1E3A8A]">
              {taskProgressLabel}
            </div>
          )}

          {importResult && (
            <div className="rounded-lg border border-[#E3E4E6] bg-white p-4">
              <h4
                className="mb-3 text-[13px] font-medium text-[#151517]"
                style={{ fontFamily: "'PingFang SC', sans-serif" }}
              >
                导入结果
              </h4>
              <div className="mb-3 flex items-center gap-4">
                <span className="text-sm text-[#151517]">
                  共 {importResult.total} 条，成功{" "}
                  {importResult.total - importResult.failedCount} 条
                  {importResult.failedCount > 0 && (
                    <>，失败 {importResult.failedCount} 条</>
                  )}
                </span>
              </div>
              {importResult.failedUsers.length > 0 && (
                <div className="max-h-40 overflow-y-auto rounded-lg border border-red-200 bg-red-50 p-3">
                  <p className="mb-2 text-xs font-medium text-red-900">
                    失败列表（用户名 / 邮箱 / 原因）：
                  </p>
                  <ul className="space-y-1 text-xs text-red-700">
                    {importResult.failedUsers.map((u, idx) => (
                      <li key={idx}>
                        {u.username ?? "—"} / {u.email ?? "—"}：
                        {u.reason ?? "—"}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}
        </div>

        <div
          className="flex shrink-0 flex-wrap items-center justify-end gap-2 border-t border-[#E3E4E6] pt-4"
          style={{
            background:
              "linear-gradient(180deg, rgba(255,255,255,0) 0%, #FFFFFF 40%)",
          }}
        >
          {errorMessage && (
            <p className="mr-auto max-w-full text-sm text-red-600">
              {errorMessage}
            </p>
          )}
          <button
            type="button"
            onClick={handleReset}
            className={outlineBtnClass}
            style={{
              fontFamily: "Geist, ui-sans-serif, system-ui, sans-serif",
            }}
          >
            重置
          </button>
          <button
            type="button"
            onClick={onClose}
            className={outlineBtnClass}
            style={{
              fontFamily: "Geist, ui-sans-serif, system-ui, sans-serif",
            }}
          >
            取消
          </button>
          <button
            type="button"
            onClick={() => void handleImport()}
            disabled={
              isSubmitting ||
              !csvContent.trim() ||
              (activeTab === "upload" && !selectedFile)
            }
            className={primaryBtnClass}
            style={{
              fontFamily: "Geist, ui-sans-serif, system-ui, sans-serif",
            }}
          >
            {isSubmitting ? "导入中..." : errorMessage ? "重试" : "开始导入"}
          </button>
        </div>
      </div>
    </div>
  );
};

export default BatchImportModal;
