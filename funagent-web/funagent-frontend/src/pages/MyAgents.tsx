import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  Bot,
  Boxes,
  FileText,
  MessageCircle,
  RefreshCw,
  Trash2,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  deleteAgentCoreAgent,
  listAgentCoreAgents,
  type AgentCoreAgentSummary,
  type AgentCoreAgentType,
} from "../api/agentCoreAgents";
import { AgentCoreAgentDetailDrawer } from "../components/AgentCoreAgentDetailDrawer";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { Button } from "../components/ui/button";
import { Card } from "../components/ui/card";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { agentHistoryPath } from "../utils/agentHistoryNavigation";

const PAGE_SIZE_OPTIONS = [9, 12, 24, 48] as const;
type VisibleAgentType = Exclude<AgentCoreAgentType, "ExternalAgent">;
type VisibleAgentSummary = AgentCoreAgentSummary & { type: VisibleAgentType };

const isVisibleAgent = (
  agent: AgentCoreAgentSummary,
): agent is VisibleAgentSummary => agent.type !== "ExternalAgent";

const TYPE_META: Record<
  VisibleAgentType,
  { label: string; className: string; Icon: typeof Bot }
> = {
  ManagedAgent: {
    label: "托管 Harness",
    className: "bg-indigo-50 text-indigo-700 ring-indigo-100",
    Icon: Bot,
  },
  CustomAgent: {
    label: "自定义镜像",
    className: "bg-cyan-50 text-cyan-700 ring-cyan-100",
    Icon: Boxes,
  },
};

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function statusClass(status?: string): string {
  const normalized = status?.toLowerCase();
  if (normalized === "running") {
    return "bg-emerald-50 text-emerald-700 ring-emerald-100";
  }
  if (normalized === "failed") {
    return "bg-red-50 text-red-700 ring-red-100";
  }
  if (
    normalized === "creating" ||
    normalized === "updating" ||
    normalized === "deleting"
  ) {
    return "bg-amber-50 text-amber-700 ring-amber-100";
  }
  return "bg-gray-50 text-gray-700 ring-gray-200";
}

export const MyAgents: React.FC = () => {
  const navigate = useNavigate();
  const { showError, showSuccess, showConfirm, closeConfirm } = useAlert();
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const [agents, setAgents] = useState<VisibleAgentSummary[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [searchKeyword, setSearchKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] =
    useState<(typeof PAGE_SIZE_OPTIONS)[number]>(12);
  const [selectedAgent, setSelectedAgent] =
    useState<VisibleAgentSummary | null>(null);
  const [deleteLoadingId, setDeleteLoadingId] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const loadAgents = useCallback(async () => {
    const isCurrent = beginRequest("agents");
    setDeleteLoadingId(null);
    if (!workspaceId) {
      setAgents([]);
      setSelectedAgent(null);
      setLoading(false);
      return;
    }
    setAgents([]);
    setSelectedAgent(null);
    setLoading(true);
    setError(null);
    try {
      const nextAgents = (await listAgentCoreAgents(workspaceId)).filter(
        isVisibleAgent,
      );
      if (isCurrent()) setAgents(nextAgents);
    } catch (reason) {
      if (isCurrent()) {
        setError(
          reason instanceof Error
            ? reason.message
            : "加载 Agent 列表失败，请重试",
        );
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, workspaceId]);

  useEffect(() => {
    if (!workspacesLoading) void loadAgents();
  }, [loadAgents, workspacesLoading]);

  useEffect(() => {
    setPage(1);
  }, [searchKeyword, pageSize, workspaceId]);

  const filteredAgents = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return agents;
    return agents.filter((agent) =>
      [agent.name, agent.agentId, agent.description, agent.type, agent.status]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    );
  }, [agents, searchKeyword]);

  const totalPages = Math.max(1, Math.ceil(filteredAgents.length / pageSize));
  const safePage = Math.min(page, totalPages);
  const visibleAgents = filteredAgents.slice(
    (safePage - 1) * pageSize,
    safePage * pageSize,
  );

  const performDelete = useCallback(
    async (
      agent: VisibleAgentSummary,
      operationWorkspaceId: string,
      isCurrent: () => boolean,
    ) => {
      if (!isCurrent()) {
        showError({ message: "工作空间已切换，请在当前工作空间重新操作" });
        return;
      }
      setDeleteLoadingId(agent.agentId);
      try {
        await deleteAgentCoreAgent(
          operationWorkspaceId,
          agent.type,
          agent.agentId,
        );
        if (isCurrent()) {
          showSuccess("删除成功");
          if (selectedAgent?.agentId === agent.agentId) setSelectedAgent(null);
          await loadAgents();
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
    [loadAgents, selectedAgent?.agentId, showError, showSuccess],
  );

  const confirmDelete = useCallback(
    (agent: VisibleAgentSummary) => {
      if (!workspaceId) return;
      const operationWorkspaceId = workspaceId;
      const isCurrent = beginRequest("delete-agent");
      showConfirm({
        title: "删除 Agent",
        message: `确定删除「${agent.name}」吗？此操作不可恢复。`,
        confirmText: "删除",
        cancelText: "取消",
        type: "danger",
        onConfirm: async () => {
          closeConfirm();
          await performDelete(agent, operationWorkspaceId, isCurrent);
        },
        onCancel: closeConfirm,
      });
    },
    [beginRequest, closeConfirm, performDelete, showConfirm, workspaceId],
  );

  return (
    <div className="relative flex h-[calc(100vh-8rem)] flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / Agent"
        title="我的 Agent"
        description="查看当前工作空间中可用的 Agent"
      />

      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder="搜索名称、Agent ID、类型或状态"
        onRefresh={() => void loadAgents()}
        refreshing={loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建 Agent",
          onClick: () => navigate("/create-agent"),
        }}
      />

      <div className="min-h-0 flex-1 overflow-y-auto">
        {error && (
          <div className="mb-4 flex items-center justify-between rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            <span>{error}</span>
            <Button
              variant="outline"
              size="sm"
              onClick={() => void loadAgents()}
            >
              <RefreshCw className="mr-1 h-4 w-4" />
              重试
            </Button>
          </div>
        )}

        {!workspaceId && !workspacesLoading && (
          <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
            请先选择有权限的工作空间
          </div>
        )}

        {loading && workspaceId && (
          <div className="flex items-center justify-center gap-2 py-20 text-sm text-muted-foreground">
            <RefreshCw className="h-4 w-4 animate-spin" />
            正在查询 Agent...
          </div>
        )}

        {!loading && workspaceId && !error && visibleAgents.length > 0 && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {visibleAgents.map((agent) => {
              const type = TYPE_META[agent.type];
              return (
                <Card
                  key={`${agent.type}:${agent.agentId}`}
                  className="group rounded-2xl border border-gray-200 bg-white p-5 shadow-sm transition-all hover:border-indigo-200 hover:shadow-md"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex min-w-0 items-start gap-3">
                      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-indigo-100 to-violet-100">
                        <type.Icon className="h-5 w-5 text-indigo-600" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="truncate text-base font-semibold text-gray-900">
                          {agent.name}
                        </h3>
                        <div className="mt-1 flex flex-wrap gap-1.5">
                          <span
                            className={`rounded-full px-2 py-0.5 text-[11px] font-medium ring-1 ${type.className}`}
                          >
                            {type.label}
                          </span>
                          <span
                            className={`rounded-full px-2 py-0.5 text-[11px] font-medium ring-1 ${statusClass(agent.status)}`}
                          >
                            {agent.status || "Unknown"}
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>

                  <p className="mt-4 line-clamp-2 min-h-10 text-sm leading-5 text-gray-600">
                    {agent.description?.trim() || "暂无描述"}
                  </p>

                  <div className="mt-4 rounded-xl bg-gray-50 p-3 text-xs text-gray-600">
                    <p className="break-all font-mono text-gray-900">
                      {agent.agentId}
                    </p>
                    <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1">
                      <span>更新：{formatDate(agent.updatedAt)}</span>
                    </div>
                  </div>

                  <div className="mt-4 flex items-center justify-end gap-2">
                    <Button
                      type="button"
                      size="sm"
                      className="bg-gray-900 text-white hover:bg-gray-800"
                      onClick={() =>
                        navigate(agentHistoryPath(agent.agentId, agent.name))
                      }
                    >
                      <MessageCircle className="mr-1 h-3.5 w-3.5" />
                      对话
                    </Button>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => setSelectedAgent(agent)}
                    >
                      <FileText className="mr-1 h-3.5 w-3.5" />
                      详情
                    </Button>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      className="text-red-600 hover:text-red-700"
                      disabled={deleteLoadingId === agent.agentId}
                      onClick={() => confirmDelete(agent)}
                    >
                      {deleteLoadingId === agent.agentId ? (
                        <RefreshCw className="mr-1 h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Trash2 className="mr-1 h-3.5 w-3.5" />
                      )}
                      {deleteLoadingId === agent.agentId ? "删除中..." : "删除"}
                    </Button>
                  </div>
                </Card>
              );
            })}
          </div>
        )}

        {!loading && workspaceId && !error && filteredAgents.length === 0 && (
          <div className="flex h-full flex-col items-center justify-center text-center">
            <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-gray-100">
              <Bot className="h-8 w-8 text-gray-400" />
            </div>
            <h3 className="text-base font-semibold text-gray-900">
              {searchKeyword ? "没有匹配的 Agent" : "当前工作空间暂无 Agent"}
            </h3>
            <p className="mt-2 max-w-md text-sm text-muted-foreground">
              {searchKeyword
                ? "请调整搜索条件"
                : "这里只展示当前用户在该工作空间中有权访问的 Agent。"}
            </p>
          </div>
        )}

        {!loading && filteredAgents.length > 0 && (
          <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-gray-100 pt-4 text-sm text-gray-600">
            <span>共 {filteredAgents.length} 个 Agent</span>
            <div className="flex items-center gap-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={safePage <= 1}
                onClick={() => setPage((current) => Math.max(1, current - 1))}
              >
                上一页
              </Button>
              <span>
                {safePage} / {totalPages}
              </span>
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={safePage >= totalPages}
                onClick={() =>
                  setPage((current) => Math.min(totalPages, current + 1))
                }
              >
                下一页
              </Button>
              <select
                value={pageSize}
                onChange={(event) =>
                  setPageSize(
                    Number(
                      event.target.value,
                    ) as (typeof PAGE_SIZE_OPTIONS)[number],
                  )
                }
                className="h-8 rounded-md border border-gray-200 bg-white px-2"
                aria-label="每页条数"
              >
                {PAGE_SIZE_OPTIONS.map((size) => (
                  <option key={size} value={size}>
                    {size} 条/页
                  </option>
                ))}
              </select>
            </div>
          </div>
        )}
      </div>

      {workspaceId && (
        <AgentCoreAgentDetailDrawer
          isOpen={selectedAgent != null}
          workspaceId={workspaceId}
          agent={selectedAgent}
          canEdit
          onClose={() => setSelectedAgent(null)}
          onUpdated={loadAgents}
          onChat={() => {
            if (!selectedAgent) return;
            setSelectedAgent(null);
            navigate(
              agentHistoryPath(selectedAgent.agentId, selectedAgent.name),
            );
          }}
        />
      )}
    </div>
  );
};
