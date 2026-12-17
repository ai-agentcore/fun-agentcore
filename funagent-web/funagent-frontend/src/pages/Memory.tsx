import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Brain, FileText, RefreshCw, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  deleteAgentCoreMemoryStore,
  listAgentCoreMemoryStores,
  type AgentCoreMemoryStore,
} from "../api/agentCoreMemories";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { Button } from "../components/ui/button";
import { useResourceDeletion } from "../hooks/useResourceDeletion";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";

function statusClass(status?: string): string {
  if (status === "Ready")
    return "bg-emerald-50 text-emerald-700 ring-emerald-100";
  if (status?.includes("Failed")) return "bg-red-50 text-red-700 ring-red-100";
  if (status === "Creating" || status === "Deleting") {
    return "bg-amber-50 text-amber-700 ring-amber-100";
  }
  return "bg-gray-50 text-gray-700 ring-gray-200";
}

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

export const Memory: React.FC = () => {
  const navigate = useNavigate();
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const [stores, setStores] = useState<AgentCoreMemoryStore[]>([]);
  const [searchKeyword, setSearchKeyword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const loadStores = useCallback(async () => {
    const isCurrent = beginRequest("memory-stores");
    if (!workspaceId) {
      setStores([]);
      setLoading(false);
      return;
    }
    setStores([]);
    setLoading(true);
    setError(null);
    try {
      const nextStores = await listAgentCoreMemoryStores(workspaceId);
      if (isCurrent()) setStores(nextStores);
    } catch (reason) {
      if (isCurrent()) {
        setError(reason instanceof Error ? reason.message : "加载记忆失败");
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, workspaceId]);

  useEffect(() => {
    if (!workspacesLoading) void loadStores();
  }, [loadStores, workspacesLoading]);

  const filteredStores = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return stores;
    return stores.filter((store) =>
      [
        store.memoryStoreName,
        store.memoryStoreId,
        store.description,
        store.status,
      ]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    );
  }, [searchKeyword, stores]);

  const { confirmDelete, deletingId } = useResourceDeletion({
    workspaceId,
    resourceLabel: "记忆",
    deleteResource: deleteAgentCoreMemoryStore,
    description: "将同时删除其中的全部记忆条目，此操作不可恢复。",
    onDeleted: () => loadStores(),
  });

  return (
    <div className="flex h-[calc(100vh-8rem)] flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / 记忆"
        title="记忆"
        description="管理当前工作空间中的记忆"
      />

      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder="搜索名称、记忆 ID 或状态"
        onRefresh={() => void loadStores()}
        refreshing={loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建记忆",
          onClick: () => navigate("/memory/create"),
        }}
      />

      <div className="min-h-0 flex-1 overflow-y-auto">
        {loading && (
          <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
            <RefreshCw className="h-4 w-4 animate-spin" />
            正在查询记忆...
          </div>
        )}

        {!loading && error && (
          <div className="flex flex-col items-center justify-center py-20">
            <p className="mb-3 text-sm text-red-600">{error}</p>
            <Button
              variant="outline"
              size="sm"
              onClick={() => void loadStores()}
            >
              重试
            </Button>
          </div>
        )}

        {!loading && !error && !workspaceId && (
          <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
            请先选择有权限的工作空间
          </div>
        )}

        {!loading && !error && workspaceId && filteredStores.length > 0 && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {filteredStores.map((store) => (
              <article
                key={store.memoryStoreName}
                className="rounded-2xl border border-gray-200 bg-white p-5 shadow-sm"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="flex min-w-0 items-start gap-3">
                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-purple-50">
                      <Brain className="h-5 w-5 text-purple-600" />
                    </div>
                    <div className="min-w-0">
                      <h3 className="truncate text-base font-semibold text-gray-900">
                        {store.memoryStoreName}
                      </h3>
                      <span
                        className={`mt-1 inline-flex rounded-full px-2 py-0.5 text-[11px] font-medium ring-1 ${statusClass(store.status)}`}
                      >
                        {store.status}
                      </span>
                    </div>
                  </div>
                </div>

                <p className="mt-4 line-clamp-2 min-h-10 text-sm leading-5 text-gray-600">
                  {store.description?.trim() || "暂无描述"}
                </p>
                <div className="mt-4 rounded-lg bg-gray-50 p-3 text-xs text-gray-600">
                  <p className="break-all font-mono text-gray-900">
                    {store.memoryStoreId || "—"}
                  </p>
                  <p className="mt-2">更新：{formatDate(store.updatedAt)}</p>
                </div>
                <div className="mt-4 flex justify-end gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      navigate(
                        `/memory/${encodeURIComponent(store.memoryStoreName)}`,
                      )
                    }
                  >
                    <FileText className="mr-1 h-3.5 w-3.5" />
                    详情
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    className="text-red-600 hover:text-red-700"
                    disabled={deletingId != null}
                    onClick={() => confirmDelete(store.memoryStoreName)}
                  >
                    {deletingId === store.memoryStoreName ? (
                      <RefreshCw className="mr-1 h-3.5 w-3.5 animate-spin" />
                    ) : (
                      <Trash2 className="mr-1 h-3.5 w-3.5" />
                    )}
                    删除
                  </Button>
                </div>
              </article>
            ))}
          </div>
        )}

        {!loading && !error && workspaceId && filteredStores.length === 0 && (
          <div className="flex h-full flex-col items-center justify-center text-center">
            <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-gray-100">
              <Brain className="h-8 w-8 text-gray-400" />
            </div>
            <h3 className="text-base font-semibold text-gray-900">
              {searchKeyword ? "没有匹配的记忆" : "暂无记忆"}
            </h3>
            <p className="mt-2 text-sm text-muted-foreground">
              {searchKeyword
                ? "请调整搜索条件"
                : "创建记忆后即可写入和检索记忆条目。"}
            </p>
          </div>
        )}
      </div>
    </div>
  );
};
