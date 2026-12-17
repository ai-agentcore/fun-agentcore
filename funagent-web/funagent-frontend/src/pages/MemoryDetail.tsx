import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  ArrowLeft,
  Brain,
  Edit,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  X,
} from "lucide-react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import {
  addAgentCoreMemory,
  deleteAgentCoreMemory,
  deleteAgentCoreMemoryStore,
  getAgentCoreMemoryStore,
  listAgentCoreMemories,
  searchAgentCoreMemories,
  updateAgentCoreMemory,
  type AgentCoreMemory,
  type AgentCoreMemoryScope,
  type AgentCoreMemoryStore,
} from "../api/agentCoreMemories";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { MemoryMcpPanel } from "../components/MemoryMcpPanel";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { useResourceDeletion } from "../hooks/useResourceDeletion";

interface VisibleMemory extends AgentCoreMemory {
  score?: number;
  similarity?: number;
}

function compactScope(
  scope?: AgentCoreMemoryScope,
): AgentCoreMemoryScope | undefined {
  const result = {
    userId: scope?.userId?.trim() || undefined,
    agentId: scope?.agentId?.trim() || undefined,
    sessionId: scope?.sessionId?.trim() || undefined,
  };
  return Object.values(result).some(Boolean) ? result : undefined;
}

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

export const MemoryDetail: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParams();
  const memoryStoreName = decodeURIComponent(id ?? "");
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const { showConfirm, closeConfirm, showError, showSuccess } = useAlert();
  const [store, setStore] = useState<AgentCoreMemoryStore | null>(null);
  const [memories, setMemories] = useState<VisibleMemory[]>([]);
  const [scope, setScope] = useState<AgentCoreMemoryScope>({});
  const [appliedScope, setAppliedScope] = useState<AgentCoreMemoryScope>({});
  const [semanticQuery, setSemanticQuery] = useState("");
  const [searchMode, setSearchMode] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [editorOpen, setEditorOpen] = useState(false);
  const [editingMemory, setEditingMemory] = useState<AgentCoreMemory | null>(
    null,
  );
  const [deleteLoadingId, setDeleteLoadingId] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<"memories" | "mcp">(
    searchParams.get("tab") === "mcp" ? "mcp" : "memories",
  );
  const beginRequest = useScopedRequestGuard(
    `${workspaceId ?? ""}:${memoryStoreName}`,
  );
  const { confirmDelete: confirmDeleteStore, deletingId: deletingStore } =
    useResourceDeletion({
      workspaceId,
      scopeKey: memoryStoreName,
      resourceLabel: "记忆",
      deleteResource: deleteAgentCoreMemoryStore,
      description: "将同时删除其中的全部记忆条目，此操作不可恢复。",
      onDeleted: () => navigate("/memory"),
    });

  const load = useCallback(async () => {
    const isCurrent = beginRequest("memory-data");
    setStore(null);
    setMemories([]);
    setEditorOpen(false);
    setEditingMemory(null);
    setDeleteLoadingId(null);
    if (!workspaceId || !memoryStoreName) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    setSearchMode(false);
    try {
      const [nextStore, nextMemories] = await Promise.all([
        getAgentCoreMemoryStore(workspaceId, memoryStoreName),
        listAgentCoreMemories(
          workspaceId,
          memoryStoreName,
          compactScope(appliedScope),
        ),
      ]);
      if (isCurrent()) {
        setStore(nextStore);
        setMemories(nextMemories);
      }
    } catch (reason) {
      if (isCurrent()) {
        setError(reason instanceof Error ? reason.message : "加载记忆详情失败");
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [appliedScope, beginRequest, memoryStoreName, workspaceId]);

  useEffect(() => {
    if (!workspacesLoading) void load();
  }, [load, workspacesLoading]);

  const runSemanticSearch = async () => {
    if (!workspaceId || !semanticQuery.trim()) return;
    const isCurrent = beginRequest("memory-data");
    setLoading(true);
    setError(null);
    try {
      const results = await searchAgentCoreMemories(
        workspaceId,
        memoryStoreName,
        {
          query: semanticQuery.trim(),
          scope: compactScope(appliedScope),
          topK: 50,
          enableRerank: true,
        },
      );
      if (isCurrent()) {
        setMemories(
          results.map((result) => ({
            ...result.memory,
            score: result.score,
            similarity: result.similarity,
          })),
        );
        setSearchMode(true);
      }
    } catch (reason) {
      if (isCurrent()) {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  };

  const confirmDelete = (memory: AgentCoreMemory) => {
    if (!workspaceId) return;
    const operationWorkspaceId = workspaceId;
    const isCurrent = beginRequest("delete-memory");
    showConfirm({
      title: "删除记忆",
      message: `确定删除记忆 ${memory.memoryId} 吗？`,
      confirmText: "删除",
      cancelText: "取消",
      type: "danger",
      onConfirm: async () => {
        closeConfirm();
        if (!isCurrent()) {
          showError({ message: "工作空间已切换，请在当前工作空间重新操作" });
          return;
        }
        setDeleteLoadingId(memory.memoryId);
        try {
          await deleteAgentCoreMemory(
            operationWorkspaceId,
            memoryStoreName,
            memory.memoryId,
          );
          if (isCurrent()) {
            showSuccess("删除成功");
            await load();
          }
        } catch (reason) {
          if (isCurrent()) {
            const options = errorToModalOptions(reason);
            if (options) showError(options);
          }
        } finally {
          if (isCurrent()) setDeleteLoadingId(null);
        }
      },
      onCancel: closeConfirm,
    });
  };

  const scopeSummary = useMemo(
    () => compactScope(appliedScope),
    [appliedScope],
  );
  return (
    <div className="flex h-[calc(100vh-3.5rem)] flex-col bg-white">
      <header className="border-b border-gray-200 px-6 py-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex min-w-0 items-center gap-4">
            <button
              type="button"
              onClick={() => navigate("/memory")}
              className="rounded-lg p-2 hover:bg-gray-50"
              aria-label="返回"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="truncate text-xl font-semibold text-gray-900">
                  {store?.memoryStoreName || memoryStoreName}
                </h1>
                {store?.status && (
                  <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-medium text-emerald-700 ring-1 ring-emerald-100">
                    {store.status}
                  </span>
                )}
              </div>
              <p className="mt-1 text-sm text-gray-500">
                {store?.description?.trim() || "记忆"}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="text-red-600 hover:text-red-700"
              disabled={
                !workspaceId || !store || loading || deletingStore != null
              }
              onClick={() => confirmDeleteStore(memoryStoreName)}
            >
              {deletingStore ? (
                <RefreshCw className="mr-1.5 h-4 w-4 animate-spin" />
              ) : (
                <Trash2 className="mr-1.5 h-4 w-4" />
              )}
              删除记忆
            </Button>
            {activeTab === "memories" && (
              <>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  disabled={loading}
                  onClick={() => void load()}
                >
                  <RefreshCw
                    className={`mr-1.5 h-4 w-4 ${loading ? "animate-spin" : ""}`}
                  />
                  刷新
                </Button>
                <Button
                  type="button"
                  size="sm"
                  className="bg-gray-900 text-white hover:bg-gray-800"
                  disabled={!workspaceId || store?.status !== "Ready"}
                  onClick={() => {
                    setEditingMemory(null);
                    setEditorOpen(true);
                  }}
                >
                  <Plus className="mr-1.5 h-4 w-4" />
                  写入记忆
                </Button>
              </>
            )}
          </div>
        </div>
      </header>

      <nav className="border-b border-gray-200 px-6" aria-label="记忆空间功能">
        <div className="flex gap-6">
          {(
            [
              ["memories", "长期记忆"],
              ["mcp", "MCP 服务"],
            ] as const
          ).map(([value, label]) => (
            <button
              key={value}
              type="button"
              onClick={() => setActiveTab(value)}
              className={`border-b-2 px-1 py-3 text-sm font-medium transition-colors ${
                activeTab === value
                  ? "border-indigo-600 text-indigo-700"
                  : "border-transparent text-gray-500 hover:text-gray-900"
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </nav>

      <main className="min-h-0 flex-1 overflow-y-auto p-5 md:p-6">
        {activeTab === "mcp" && workspaceId ? (
          <MemoryMcpPanel
            workspaceId={workspaceId}
            memoryStoreName={memoryStoreName}
            storeReady={store?.status === "Ready"}
          />
        ) : (
          <>
            <section className="mb-5 rounded-xl border border-gray-200 bg-gray-50/50 p-4">
              <div className="mb-3">
                <h2 className="text-sm font-semibold text-gray-900">
                  筛选条件
                </h2>
                <p className="mt-1 text-xs text-gray-500">
                  按用户、Agent 或会话筛选长期记忆，不会修改记忆数据。
                </p>
              </div>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
                {(["userId", "agentId", "sessionId"] as const).map((field) => (
                  <div key={field}>
                    <label className="mb-1 block text-xs font-medium text-gray-600">
                      {field}
                    </label>
                    <Input
                      value={scope[field] ?? ""}
                      onChange={(event) =>
                        setScope((current) => ({
                          ...current,
                          [field]: event.target.value,
                        }))
                      }
                      placeholder={`按 ${field} 过滤`}
                    />
                  </div>
                ))}
              </div>
              <div className="mt-3 flex justify-end">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => setAppliedScope(scope)}
                >
                  筛选
                </Button>
              </div>
            </section>

            <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center">
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
                <Input
                  value={semanticQuery}
                  onChange={(event) => setSemanticQuery(event.target.value)}
                  onKeyDown={(event) => {
                    if (event.key === "Enter") void runSemanticSearch();
                  }}
                  placeholder="输入自然语言进行语义检索"
                  className="pl-9"
                />
              </div>
              <Button
                type="button"
                variant="outline"
                disabled={loading || !semanticQuery.trim()}
                onClick={() => void runSemanticSearch()}
              >
                语义检索
              </Button>
              {searchMode && (
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => {
                    setSemanticQuery("");
                    void load();
                  }}
                >
                  清除检索
                </Button>
              )}
            </div>

            {scopeSummary && (
              <p className="mb-3 text-xs text-gray-500">
                当前作用域：{JSON.stringify(scopeSummary)}
              </p>
            )}

            {loading && (
              <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
                <RefreshCw className="h-4 w-4 animate-spin" />
                正在加载记忆...
              </div>
            )}

            {!loading && error && (
              <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                {error}
              </div>
            )}

            {!loading && !error && memories.length === 0 && (
              <div className="flex flex-col items-center justify-center py-20 text-center">
                <Brain className="mb-4 h-12 w-12 text-gray-300" />
                <h2 className="font-semibold text-gray-900">
                  {searchMode ? "没有匹配的记忆" : "暂无记忆"}
                </h2>
                <p className="mt-2 text-sm text-gray-500">
                  {searchMode
                    ? "请调整查询或作用域"
                    : "点击“写入记忆”添加第一条长期记忆。"}
                </p>
              </div>
            )}

            {!loading && !error && memories.length > 0 && (
              <div className="overflow-hidden rounded-xl border border-gray-200">
                <table className="w-full table-fixed">
                  <thead className="bg-gray-50 text-left text-xs font-medium text-gray-500">
                    <tr>
                      <th className="w-[42%] px-4 py-3">内容</th>
                      <th className="w-[24%] px-4 py-3">作用域</th>
                      <th className="w-[18%] px-4 py-3">更新时间</th>
                      <th className="w-[16%] px-4 py-3 text-right">操作</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100 bg-white">
                    {memories.map((memory) => (
                      <tr
                        key={memory.memoryId}
                        className="align-top hover:bg-gray-50/70"
                      >
                        <td className="px-4 py-3">
                          <p className="line-clamp-3 whitespace-pre-wrap text-sm leading-5 text-gray-900">
                            {memory.content?.text || "—"}
                          </p>
                          <p className="mt-1 break-all font-mono text-[11px] text-gray-400">
                            {memory.memoryId}
                          </p>
                          {(memory.score != null ||
                            memory.similarity != null) && (
                            <p className="mt-1 text-xs text-indigo-600">
                              score: {memory.score ?? "—"} · similarity:{" "}
                              {memory.similarity ?? "—"}
                            </p>
                          )}
                        </td>
                        <td className="px-4 py-3 text-xs text-gray-600">
                          <p>user: {memory.scope?.userId || "—"}</p>
                          <p>agent: {memory.scope?.agentId || "—"}</p>
                          <p>session: {memory.scope?.sessionId || "—"}</p>
                        </td>
                        <td className="px-4 py-3 text-xs text-gray-500">
                          {formatDate(memory.updatedAt)}
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex justify-end gap-1">
                            <button
                              type="button"
                              title="编辑"
                              className="rounded p-2 text-gray-500 hover:bg-gray-100 hover:text-gray-900"
                              onClick={() => {
                                setEditingMemory(memory);
                                setEditorOpen(true);
                              }}
                            >
                              <Edit className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              title="删除"
                              disabled={deleteLoadingId === memory.memoryId}
                              className="rounded p-2 text-gray-500 hover:bg-red-50 hover:text-red-600 disabled:opacity-50"
                              onClick={() => confirmDelete(memory)}
                            >
                              {deleteLoadingId === memory.memoryId ? (
                                <RefreshCw className="h-4 w-4 animate-spin" />
                              ) : (
                                <Trash2 className="h-4 w-4" />
                              )}
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </main>

      {workspaceId && (
        <MemoryEditorModal
          isOpen={editorOpen}
          workspaceId={workspaceId}
          memoryStoreName={memoryStoreName}
          memory={editingMemory}
          onClose={() => {
            setEditorOpen(false);
            setEditingMemory(null);
          }}
          onSaved={async () => {
            setEditorOpen(false);
            setEditingMemory(null);
            showSuccess(editingMemory ? "更新成功" : "写入成功");
            await load();
          }}
        />
      )}
    </div>
  );
};

interface MemoryEditorModalProps {
  isOpen: boolean;
  workspaceId: string;
  memoryStoreName: string;
  memory: AgentCoreMemory | null;
  onClose: () => void;
  onSaved: () => Promise<void>;
}

const MemoryEditorModal: React.FC<MemoryEditorModalProps> = ({
  isOpen,
  workspaceId,
  memoryStoreName,
  memory,
  onClose,
  onSaved,
}) => {
  const { showError } = useAlert();
  const [text, setText] = useState("");
  const [scope, setScope] = useState<AgentCoreMemoryScope>({});
  const [metadataText, setMetadataText] = useState("{}");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isOpen) return;
    setText(memory?.content?.text ?? "");
    setScope(memory?.scope ?? {});
    setMetadataText(JSON.stringify(memory?.metadata ?? {}, null, 2));
  }, [isOpen, memory]);

  if (!isOpen) return null;

  const submit = async () => {
    if (!text.trim()) {
      showError({ message: "请输入记忆内容" });
      return;
    }
    let metadata: Record<string, string>;
    try {
      const parsed = JSON.parse(metadataText || "{}") as unknown;
      if (
        !parsed ||
        typeof parsed !== "object" ||
        Array.isArray(parsed) ||
        Object.values(parsed).some((value) => typeof value !== "string")
      ) {
        throw new Error();
      }
      metadata = parsed as Record<string, string>;
    } catch {
      showError({ message: "metadata 必须是字符串键值对 JSON 对象" });
      return;
    }

    setSubmitting(true);
    try {
      if (memory) {
        await updateAgentCoreMemory(
          workspaceId,
          memoryStoreName,
          memory.memoryId,
          { text: text.trim(), metadata },
        );
      } else {
        await addAgentCoreMemory(workspaceId, memoryStoreName, {
          sync: true,
          text: text.trim(),
          scope: compactScope(scope),
          metadata,
        });
      }
      await onSaved();
    } catch (reason) {
      const options = errorToModalOptions(reason);
      if (options) showError(options);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-[9999] flex items-center justify-center bg-black/40 p-4">
      <div className="flex max-h-[92vh] w-full max-w-2xl flex-col overflow-hidden rounded-2xl bg-white shadow-2xl">
        <div className="flex items-center justify-between border-b px-6 py-4">
          <div>
            <h2 className="text-lg font-semibold text-gray-900">
              {memory ? "编辑记忆" : "写入记忆"}
            </h2>
            <p className="mt-1 text-xs text-gray-500">{memoryStoreName}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            disabled={submitting}
            className="rounded-lg p-2 text-gray-400 hover:bg-gray-100"
            aria-label="关闭"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="min-h-0 flex-1 space-y-5 overflow-y-auto p-6">
          <div>
            <label className="mb-2 block text-sm font-medium text-gray-900">
              记忆文本 <span className="text-red-500">*</span>
            </label>
            <textarea
              value={text}
              onChange={(event) => setText(event.target.value)}
              maxLength={32000}
              className="min-h-36 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
            />
            <p className="mt-1 text-right text-xs text-gray-400">
              {text.length}/32000
            </p>
          </div>

          {!memory && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              {(["userId", "agentId", "sessionId"] as const).map((field) => (
                <div key={field}>
                  <label className="mb-1 block text-xs font-medium text-gray-600">
                    {field}
                  </label>
                  <Input
                    value={scope[field] ?? ""}
                    onChange={(event) =>
                      setScope((current) => ({
                        ...current,
                        [field]: event.target.value,
                      }))
                    }
                  />
                </div>
              ))}
            </div>
          )}

          <div>
            <label className="mb-2 block text-sm font-medium text-gray-900">
              Metadata（JSON）
            </label>
            <textarea
              value={metadataText}
              onChange={(event) => setMetadataText(event.target.value)}
              className="min-h-28 w-full resize-y rounded-lg border border-gray-300 p-3 font-mono text-xs outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
            />
          </div>
        </div>

        <div className="flex justify-end gap-3 border-t px-6 py-4">
          <Button
            type="button"
            variant="outline"
            onClick={onClose}
            disabled={submitting}
          >
            取消
          </Button>
          <Button
            type="button"
            className="bg-gray-900 text-white hover:bg-gray-800"
            onClick={() => void submit()}
            disabled={submitting || !text.trim()}
          >
            {submitting ? "提交中..." : memory ? "保存" : "写入"}
          </Button>
        </div>
      </div>
    </div>
  );
};
