import React, { useCallback, useEffect, useMemo, useState } from "react";
import { FileText, RefreshCw, Server, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  deleteAgentCoreMcpServer,
  listAgentCoreMcpServers,
  type AgentCoreMcpServer,
} from "../api/agentCoreTools";
import { AgentCoreMcpDetailDrawer } from "../components/AgentCoreMcpDetailDrawer";
import { Button } from "../components/ui/button";
import { Card } from "../components/ui/card";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { useResourceDeletion } from "../hooks/useResourceDeletion";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";

export const Tools: React.FC = () => {
  const navigate = useNavigate();
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  const [items, setItems] = useState<AgentCoreMcpServer[]>([]);
  const [searchKeyword, setSearchKeyword] = useState("");
  const [loading, setLoading] = useState(Boolean(workspaceId));
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<AgentCoreMcpServer | null>(null);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const load = useCallback(async () => {
    const isCurrent = beginRequest("tools");
    if (!workspaceId) {
      setItems([]);
      setSelected(null);
      setLoading(false);
      return;
    }
    setItems([]);
    setSelected(null);
    setLoading(true);
    setError(null);
    try {
      const servers = await listAgentCoreMcpServers(workspaceId);
      if (isCurrent()) {
        setItems(
          servers.filter((item) => item.officialTag !== "KNOWLEDGE_BASE"),
        );
      }
    } catch (reason) {
      if (isCurrent()) {
        setItems([]);
        setError(
          reason instanceof Error ? reason.message : "加载 MCP Server 失败",
        );
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, workspaceId]);

  useEffect(() => {
    void load();
  }, [load]);

  const filteredItems = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return items;
    return items.filter((item) =>
      [
        item.name,
        item.description,
        item.mcpServerId,
        item.type,
        item.endpoint,
        ...(item.addresses ?? []),
      ].some((value) => value?.toLowerCase().includes(keyword)),
    );
  }, [items, searchKeyword]);

  const { confirmDelete, deletingId } = useResourceDeletion({
    workspaceId,
    resourceLabel: "工具",
    deleteResource: deleteAgentCoreMcpServer,
    onDeleted: async () => {
      setSelected(null);
      await load();
    },
  });

  return (
    <div className="flex h-[calc(100vh-8rem)] flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / 工具"
        title="工具"
        description="查看当前工作空间中已授权的 MCP Server"
      />

      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder="搜索 MCP Server"
        onRefresh={() => void load()}
        refreshing={loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建工具",
          onClick: () => navigate("/tools/create"),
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
            当前工作空间暂无工具
          </div>
        )}
        {!loading && !error && filteredItems.length > 0 && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
            {filteredItems.map((item) => (
              <Card
                key={item.mcpServerId}
                className="rounded-2xl border border-gray-200/80 bg-white p-5"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="flex min-w-0 items-start gap-3">
                    <div className="rounded-xl bg-indigo-50 p-2.5 text-indigo-700">
                      <Server className="h-5 w-5" />
                    </div>
                    <div className="min-w-0">
                      <h3 className="truncate text-lg font-semibold text-gray-900">
                        {item.name}
                      </h3>
                      <p className="mt-1 truncate text-xs text-gray-400">
                        {item.mcpServerId}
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
                  {item.type && (
                    <span className="rounded-md bg-indigo-50 px-2 py-1 text-indigo-700">
                      {item.type}
                    </span>
                  )}
                  {item.protocol && (
                    <span className="rounded-md bg-gray-100 px-2 py-1 text-gray-600">
                      {item.protocol}
                    </span>
                  )}
                  {item.permissionMode && (
                    <span className="rounded-md bg-gray-100 px-2 py-1 text-gray-600">
                      {item.permissionMode}
                    </span>
                  )}
                </div>
                <p
                  className="mt-4 truncate border-t border-gray-100 pt-3 text-xs text-gray-500"
                  title={item.endpoint ?? item.addresses?.[0]}
                >
                  {item.endpoint ?? item.addresses?.[0] ?? "暂无 Endpoint"}
                </p>
                <div className="mt-4 flex justify-end gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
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
                    onClick={() => confirmDelete(item.mcpServerId!, item.name)}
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
            ))}
          </div>
        )}
      </div>

      {workspaceId && (
        <AgentCoreMcpDetailDrawer
          isOpen={selected != null}
          workspaceId={workspaceId}
          server={selected}
          onClose={() => setSelected(null)}
          onEdit={(serverId) => navigate(`/tools/${serverId}/edit`)}
          onDelete={(server) => {
            if (server.mcpServerId)
              confirmDelete(server.mcpServerId, server.name);
          }}
        />
      )}
    </div>
  );
};
