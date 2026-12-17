import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  BookOpen,
  ExternalLink,
  FileText,
  RefreshCw,
  Trash2,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { listAgentCoreKnowledgeBaseConnections } from "../api/agentCoreKnowledgeBases";
import type { KnowledgeBaseConnectionResult } from "../api/dto/funagent";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { AgentCoreMcpDetailDrawer } from "../components/AgentCoreMcpDetailDrawer";
import { Button } from "../components/ui/button";
import { Card } from "../components/ui/card";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { deleteAgentCoreMcpServer } from "../api/agentCoreTools";
import { useResourceDeletion } from "../hooks/useResourceDeletion";

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

export const KnowledgeBaseConnections: React.FC = () => {
  const navigate = useNavigate();
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  const [items, setItems] = useState<KnowledgeBaseConnectionResult[]>([]);
  const [selected, setSelected] =
    useState<KnowledgeBaseConnectionResult | null>(null);
  const [searchKeyword, setSearchKeyword] = useState("");
  const [loading, setLoading] = useState(Boolean(workspaceId));
  const [error, setError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const load = useCallback(async () => {
    const isCurrent = beginRequest("knowledge-bases");
    setSelected(null);
    if (!workspaceId) {
      setItems([]);
      setLoading(false);
      return;
    }
    setItems([]);
    setLoading(true);
    setError(null);
    try {
      const nextItems =
        await listAgentCoreKnowledgeBaseConnections(workspaceId);
      if (isCurrent()) setItems(nextItems);
    } catch (reason) {
      if (isCurrent()) {
        setItems([]);
        setError(reason instanceof Error ? reason.message : "加载知识库失败");
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, workspaceId]);

  useEffect(() => {
    void load();
  }, [load]);

  const { confirmDelete, deletingId } = useResourceDeletion({
    workspaceId,
    resourceLabel: "知识库连接",
    deleteResource: deleteAgentCoreMcpServer,
    description: "仅删除连接，不会删除知识库中的原始文档。此操作不可恢复。",
    onDeleted: async () => {
      setSelected(null);
      await load();
    },
  });

  const filteredItems = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return items;
    return items.filter((item) =>
      [
        item.name,
        item.description,
        item.endpoint,
        ...(item.addresses ?? []),
        ...(item.customTags ?? []),
      ].some((value) => value?.toLowerCase().includes(keyword)),
    );
  }, [items, searchKeyword]);

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder="搜索知识库"
        onRefresh={() => void load()}
        refreshing={loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建知识库连接",
          onClick: () => navigate("/knowledge-bases/create"),
        }}
      />

      <div className="min-h-0 flex-1 overflow-y-auto">
        {loading && (
          <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
            <RefreshCw className="h-5 w-5 animate-spin" /> 加载中...
          </div>
        )}
        {!loading && error && (
          <div className="flex flex-col items-center justify-center gap-3 py-20">
            <p className="text-sm text-red-600">{error}</p>
            <Button variant="outline" onClick={() => void load()}>
              重试
            </Button>
          </div>
        )}
        {!loading && !error && !workspaceId && (
          <div className="py-20 text-center text-sm text-gray-500">
            请先选择工作空间
          </div>
        )}
        {!loading && !error && workspaceId && filteredItems.length === 0 && (
          <div className="py-20 text-center text-sm text-gray-500">
            当前工作空间暂无可用的知识库连接
          </div>
        )}
        {!loading && !error && filteredItems.length > 0 && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {filteredItems.map((item) => {
              const address = item.endpoint ?? item.addresses?.[0];
              return (
                <Card
                  key={item.mcpServerId ?? item.name}
                  className="rounded-2xl border border-gray-200/80 bg-white p-5"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex min-w-0 items-start gap-3">
                      <div className="rounded-xl bg-emerald-50 p-2.5 text-emerald-700">
                        <BookOpen className="h-5 w-5" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="truncate text-lg font-semibold text-gray-900">
                          {item.name || "未命名知识库"}
                        </h3>
                        <p className="mt-1 text-xs text-gray-400">
                          更新于 {formatDate(item.updatedAt)}
                        </p>
                      </div>
                    </div>
                    {item.status && (
                      <span className="rounded-full bg-gray-100 px-2 py-1 text-xs text-gray-600">
                        {item.status}
                      </span>
                    )}
                  </div>
                  <p className="mt-4 line-clamp-2 min-h-10 text-sm text-gray-500">
                    {item.description?.trim() || "暂无描述"}
                  </p>
                  <div className="mt-4 flex flex-wrap gap-2 text-xs">
                    {item.protocol && (
                      <span className="rounded-md bg-emerald-50 px-2 py-1 text-emerald-700">
                        {item.protocol}
                      </span>
                    )}
                    {(item.customTags ?? []).map((tag) => (
                      <span
                        key={tag}
                        className="rounded-md bg-gray-100 px-2 py-1 text-gray-600"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>
                  <div className="mt-4 flex items-center gap-2 border-t border-gray-100 pt-3 text-xs text-gray-500">
                    <ExternalLink className="h-3.5 w-3.5 shrink-0" />
                    <span className="truncate" title={address}>
                      {address ?? "暂无连接地址"}
                    </span>
                  </div>
                  <div className="mt-4 flex justify-end gap-2">
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      disabled={!item.mcpServerId}
                      onClick={() => setSelected(item)}
                    >
                      <FileText className="mr-1 h-3.5 w-3.5" />
                      详情
                    </Button>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      className="text-red-600 hover:text-red-700"
                      disabled={!item.mcpServerId || deletingId != null}
                      onClick={() =>
                        confirmDelete(item.mcpServerId!, item.name)
                      }
                    >
                      {deletingId === item.mcpServerId ? (
                        <RefreshCw className="mr-1 h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Trash2 className="mr-1 h-3.5 w-3.5" />
                      )}
                      删除
                    </Button>
                  </div>
                </Card>
              );
            })}
          </div>
        )}
      </div>
      {workspaceId && (
        <AgentCoreMcpDetailDrawer
          isOpen={selected != null}
          workspaceId={workspaceId}
          server={selected}
          resourceLabel="知识库"
          onClose={() => setSelected(null)}
          onDelete={(server) => {
            if (server.mcpServerId)
              confirmDelete(server.mcpServerId, server.name);
          }}
        />
      )}
    </div>
  );
};
