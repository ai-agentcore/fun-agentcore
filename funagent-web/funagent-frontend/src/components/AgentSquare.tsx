import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Bot, FileText, MessageCircle, RefreshCw } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  listAgentCoreAgents,
  type AgentCoreAgentSummary,
  type AgentCoreAgentType,
} from "../api/agentCoreAgents";
import { AgentCoreAgentDetailDrawer } from "./AgentCoreAgentDetailDrawer";
import { Button } from "./ui/button";
import { Card } from "./ui/card";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { agentHistoryPath } from "../utils/agentHistoryNavigation";

const DEFAULT_PAGE_SIZE = 12;
const PAGE_SIZE_OPTIONS = [12, 15, 20] as const;
type VisibleAgentType = Exclude<AgentCoreAgentType, "ExternalAgent">;
type VisibleAgentSummary = AgentCoreAgentSummary & { type: VisibleAgentType };

const isVisibleAgent = (
  agent: AgentCoreAgentSummary,
): agent is VisibleAgentSummary => agent.type !== "ExternalAgent";

const TYPE_LABEL: Record<VisibleAgentType, string> = {
  ManagedAgent: "托管 Harness",
  CustomAgent: "自定义镜像",
};

export interface AgentSquareProps {
  searchKeyword: string;
  workspaceId?: string | null;
  onTotalChange?: (total: number) => void;
  onLoadingChange?: (loading: boolean) => void;
  refreshKey?: number;
}

function statusClass(status?: string): string {
  const value = status?.toLowerCase();
  if (value === "running") {
    return "bg-emerald-50 text-emerald-700 ring-emerald-200";
  }
  if (value === "failed") {
    return "bg-red-50 text-red-700 ring-red-200";
  }
  if (value === "creating" || value === "updating") {
    return "bg-amber-50 text-amber-700 ring-amber-200";
  }
  return "bg-gray-50 text-gray-700 ring-gray-200";
}

export const AgentSquare: React.FC<AgentSquareProps> = ({
  searchKeyword,
  workspaceId,
  onTotalChange,
  onLoadingChange,
  refreshKey,
}) => {
  const navigate = useNavigate();
  const [agents, setAgents] = useState<VisibleAgentSummary[]>([]);
  const [selectedAgent, setSelectedAgent] =
    useState<VisibleAgentSummary | null>(null);
  const [pageNumber, setPageNumber] = useState(1);
  const [pageSize, setPageSize] = useState<number>(DEFAULT_PAGE_SIZE);
  const [loading, setLoading] = useState(Boolean(workspaceId));
  const [error, setError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const fetchList = useCallback(async () => {
    const isCurrent = beginRequest("agents");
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
    void fetchList();
  }, [fetchList, refreshKey]);

  useEffect(() => {
    onLoadingChange?.(loading);
  }, [loading, onLoadingChange]);

  useEffect(() => {
    setPageNumber(1);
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

  useEffect(() => {
    onTotalChange?.(filteredAgents.length);
  }, [filteredAgents.length, onTotalChange]);

  const totalPages = Math.max(1, Math.ceil(filteredAgents.length / pageSize));
  const safePage = Math.min(pageNumber, totalPages);
  const visibleAgents = filteredAgents.slice(
    (safePage - 1) * pageSize,
    safePage * pageSize,
  );

  return (
    <>
      <div className="flex h-full flex-col">
        <div className="min-h-0 flex-1 overflow-y-auto">
          {loading && (
            <div className="flex flex-col items-center justify-center py-20">
              <RefreshCw className="mb-3 h-9 w-9 animate-spin text-gray-400" />
              <span className="text-sm text-gray-500">正在查询 Agent...</span>
            </div>
          )}

          {!loading && error && (
            <div className="flex flex-col items-center justify-center py-20">
              <p className="mb-3 text-sm text-red-600">{error}</p>
              <Button
                type="button"
                variant="outline"
                onClick={() => void fetchList()}
              >
                重试
              </Button>
            </div>
          )}

          {!loading && !error && !workspaceId && (
            <div className="py-10 text-center text-muted-foreground">
              请先选择有权限的工作空间
            </div>
          )}

          {!loading && !error && workspaceId && visibleAgents.length === 0 && (
            <div className="py-10 text-center text-muted-foreground">
              {searchKeyword ? "暂无匹配的 Agent" : "暂无可访问的 Agent"}
            </div>
          )}

          {!loading && !error && visibleAgents.length > 0 && (
            <>
              <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
                {visibleAgents.map((agent) => (
                  <Card
                    key={`${agent.type}:${agent.agentId}`}
                    className="group rounded-xl border border-gray-200/80 bg-white p-5 transition-all hover:border-indigo-300/60 hover:shadow-md"
                  >
                    <div className="flex items-start gap-3">
                      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-indigo-100 via-sky-100 to-violet-100">
                        <Bot className="h-5 w-5 text-indigo-600" />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <h3 className="truncate text-lg font-semibold">
                            {agent.name}
                          </h3>
                          <span
                            className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ring-1 ${statusClass(agent.status)}`}
                          >
                            {agent.status || "Unknown"}
                          </span>
                        </div>
                        <p className="mt-1 text-xs text-muted-foreground">
                          {TYPE_LABEL[agent.type]}
                        </p>
                      </div>
                    </div>

                    <p className="mt-4 line-clamp-2 min-h-10 text-sm leading-5 text-muted-foreground">
                      {agent.description?.trim() || "暂无描述"}
                    </p>

                    <div className="mt-4 rounded-lg bg-gray-50 px-3 py-2.5 text-xs text-gray-600">
                      <p className="break-all font-mono text-gray-900">
                        {agent.agentId}
                      </p>
                    </div>

                    <div className="mt-4 flex justify-end gap-2">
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
                    </div>
                  </Card>
                ))}
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm text-muted-foreground">
                <span>共 {filteredAgents.length} 个 Agent</span>
                <div className="flex items-center gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={safePage <= 1}
                    onClick={() =>
                      setPageNumber((page) => Math.max(1, page - 1))
                    }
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
                      setPageNumber((page) => Math.min(totalPages, page + 1))
                    }
                  >
                    下一页
                  </Button>
                  <select
                    value={pageSize}
                    onChange={(event) =>
                      setPageSize(Number(event.target.value))
                    }
                    className="h-8 rounded-md border border-gray-200 bg-white px-2 text-sm"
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
            </>
          )}
        </div>
      </div>

      {workspaceId && (
        <AgentCoreAgentDetailDrawer
          isOpen={selectedAgent != null}
          workspaceId={workspaceId}
          agent={selectedAgent}
          canEdit={false}
          onClose={() => setSelectedAgent(null)}
          onChat={() => {
            if (!selectedAgent) return;
            setSelectedAgent(null);
            navigate(
              agentHistoryPath(selectedAgent.agentId, selectedAgent.name),
            );
          }}
        />
      )}
    </>
  );
};
