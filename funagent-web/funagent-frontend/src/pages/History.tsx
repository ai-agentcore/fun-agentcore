import React, { useCallback, useEffect, useRef, useState } from "react";
import {
  Archive,
  Bot,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Loader2,
  MessageCircle,
  Plus,
  RefreshCw,
} from "lucide-react";
import { useSearchParams } from "react-router-dom";
import {
  listAgentSessionSummaries,
  listLlmSessions,
  type AgentSessionSummaryResult,
  type LlmSessionResult,
} from "../api/llmSessions";
import { AgentConversation } from "../components/AgentConversation";
import { Button } from "../components/ui/button";
import { useWorkspace } from "../contexts/WorkspaceContext";

const PAGE_SIZE = 20;
const SESSION_PAGE_SIZE = 100;

function formatTime(value?: number): string {
  if (!value) return "";
  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(new Date(value));
}

export const History: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const { currentWorkspaceId: workspaceId, loading: workspaceLoading } =
    useWorkspace();
  const activeAgentId = searchParams.get("agentId") || "";
  const activeAgentNameFromQuery = searchParams.get("agentName") || "";
  const activeSessionId = searchParams.get("sessionId") || "";

  const variableScope = `${workspaceId}:${activeAgentId}:${activeSessionId || "new"}`;
  const [conversationVariables, setConversationVariables] = useState<
    Record<string, Record<string, string>>
  >({});

  const [summaries, setSummaries] = useState<AgentSessionSummaryResult[]>([]);
  const [expanded, setExpanded] = useState<Set<string>>(new Set());
  const [sessionsByAgent, setSessionsByAgent] = useState<
    Record<string, LlmSessionResult[]>
  >({});
  const [loadingAgents, setLoadingAgents] = useState<Set<string>>(new Set());
  const [selected, setSelected] = useState<LlmSessionResult | null>(null);
  const [pageNumber, setPageNumber] = useState(1);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [leftWidth, setLeftWidth] = useState(340);
  const [resizing, setResizing] = useState(false);
  const resizeStartX = useRef(0);
  const resizeStartWidth = useRef(340);

  const load = useCallback(
    async (page: number, quiet = false) => {
      if (!workspaceId) return;
      if (!quiet) setLoading(true);
      setError(null);
      try {
        const summaryPage = await listAgentSessionSummaries(
          workspaceId,
          page,
          PAGE_SIZE,
        );
        setSummaries(summaryPage.data ?? []);
        setPageNumber(summaryPage.pageNumber || page);
        setTotal(summaryPage.total || 0);
      } catch (reason) {
        setError(reason instanceof Error ? reason.message : "加载使用历史失败");
      } finally {
        if (!quiet) setLoading(false);
      }
    },
    [workspaceId],
  );

  const loadAgentSessions = useCallback(
    async (agentId: string) => {
      if (!workspaceId) return [];
      setLoadingAgents((current) => new Set(current).add(agentId));
      try {
        const page = await listLlmSessions(
          workspaceId,
          agentId,
          1,
          SESSION_PAGE_SIZE,
        );
        const sessions = page.data ?? [];
        setSessionsByAgent((current) => ({ ...current, [agentId]: sessions }));
        return sessions;
      } catch {
        setSessionsByAgent((current) => ({ ...current, [agentId]: [] }));
        return [];
      } finally {
        setLoadingAgents((current) => {
          const next = new Set(current);
          next.delete(agentId);
          return next;
        });
      }
    },
    [workspaceId],
  );

  useEffect(() => {
    setExpanded(new Set());
    setSessionsByAgent({});
    setSelected(null);
    setPageNumber(1);
    if (!workspaceLoading && workspaceId) void load(1);
  }, [load, workspaceId, workspaceLoading]);

  useEffect(() => {
    if (!activeAgentId || !workspaceId) return;
    setExpanded((current) => new Set(current).add(activeAgentId));
    void loadAgentSessions(activeAgentId).then((sessions) => {
      if (!activeSessionId) {
        setSelected(null);
        return;
      }
      setSelected(
        sessions.find((session) => session.sessionId === activeSessionId) ??
          null,
      );
    });
  }, [activeAgentId, activeSessionId, loadAgentSessions, workspaceId]);

  useEffect(() => {
    if (!resizing) return;
    const onMove = (event: MouseEvent) => {
      const width =
        resizeStartWidth.current + event.clientX - resizeStartX.current;
      setLeftWidth(Math.max(280, Math.min(560, width)));
    };
    const onUp = () => setResizing(false);
    document.addEventListener("mousemove", onMove);
    document.addEventListener("mouseup", onUp);
    document.body.style.cursor = "col-resize";
    document.body.style.userSelect = "none";
    return () => {
      document.removeEventListener("mousemove", onMove);
      document.removeEventListener("mouseup", onUp);
      document.body.style.cursor = "";
      document.body.style.userSelect = "";
    };
  }, [resizing]);

  const totalPages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const activeSummary = summaries.find(
    (summary) => summary.agentId === activeAgentId,
  );
  const activeAgentName =
    selected?.agentName ||
    activeAgentNameFromQuery ||
    activeSummary?.agentName ||
    activeAgentId;

  const openConversation = (
    agentId: string,
    agentName?: string,
    session?: LlmSessionResult,
  ) => {
    const next = new URLSearchParams({ agentId });
    if (agentName) next.set("agentName", agentName);
    if (session) next.set("sessionId", session.sessionId);
    if (!session) {
      setConversationVariables((current) => ({
        ...current,
        [`${workspaceId}:${agentId}:new`]: {},
      }));
    }
    setSelected(session ?? null);
    setSearchParams(next);
  };

  const toggleAgent = async (agentId: string) => {
    const opening = !expanded.has(agentId);
    setExpanded((current) => {
      const next = new Set(current);
      if (opening) next.add(agentId);
      else next.delete(agentId);
      return next;
    });
    if (opening && !sessionsByAgent[agentId]) {
      await loadAgentSessions(agentId);
    }
  };

  const refreshConversationHistory = async (sessionId: string) => {
    if (!activeAgentId) return;
    const sessions = await loadAgentSessions(activeAgentId);
    const persistedSession = sessions.find(
      (session) => session.sessionId === sessionId,
    );
    if (persistedSession) {
      if (!activeSessionId) {
        setConversationVariables((current) => ({
          ...current,
          [`${workspaceId}:${activeAgentId}:${sessionId}`]:
            current[variableScope] ?? {},
        }));
      }
      setSelected(persistedSession);
      const next = new URLSearchParams({ agentId: activeAgentId, sessionId });
      if (activeAgentName) next.set("agentName", activeAgentName);
      setSearchParams(next, { replace: true });
    }
    await load(pageNumber, true);
  };

  return (
    <div className="flex h-[calc(100vh-4rem)] min-h-0 overflow-hidden bg-white">
      <section
        className="flex shrink-0 flex-col border-r border-gray-200 bg-gray-50/50"
        style={{ width: leftWidth }}
      >
        <div className="flex items-center justify-between border-b border-gray-200 bg-white px-4 py-4">
          <div>
            <h1 className="text-base font-semibold text-gray-900">使用历史</h1>
            <p className="mt-1 text-xs text-gray-500">
              当前工作空间的 Agent 对话
            </p>
          </div>
          <button
            type="button"
            className="rounded-lg p-2 text-gray-500 hover:bg-gray-100"
            disabled={loading || !workspaceId}
            onClick={() => void load(pageNumber)}
            aria-label="刷新使用历史"
          >
            <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
          </button>
        </div>

        <div className="min-h-0 flex-1 overflow-y-auto">
          {workspaceLoading || loading ? (
            <div className="flex items-center justify-center gap-2 py-12 text-sm text-gray-500">
              <Loader2 className="h-4 w-4 animate-spin" />
              加载中...
            </div>
          ) : !workspaceId ? (
            <p className="px-4 py-12 text-center text-sm text-gray-500">
              请先选择工作空间
            </p>
          ) : error ? (
            <div className="px-4 py-12 text-center">
              <p className="text-sm text-red-600">{error}</p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-4"
                onClick={() => void load(pageNumber)}
              >
                重试
              </Button>
            </div>
          ) : summaries.length === 0 ? (
            <div className="flex flex-col items-center justify-center px-4 py-12 text-center">
              <Archive className="mb-3 h-10 w-10 text-gray-300" />
              <p className="text-sm text-gray-500">暂无使用历史</p>
            </div>
          ) : (
            summaries.map((agent) => {
              const isExpanded = expanded.has(agent.agentId);
              const sessions = sessionsByAgent[agent.agentId] ?? [];
              return (
                <div key={agent.agentId} className="border-b border-gray-200">
                  <div className="flex items-center gap-2 px-3 py-2 hover:bg-gray-100/70">
                    <button
                      type="button"
                      className="flex min-w-0 flex-1 items-center gap-2 py-1 text-left"
                      onClick={() => void toggleAgent(agent.agentId)}
                    >
                      {isExpanded ? (
                        <ChevronDown className="h-4 w-4 shrink-0 text-gray-400" />
                      ) : (
                        <ChevronRight className="h-4 w-4 shrink-0 text-gray-400" />
                      )}
                      <Bot className="h-4 w-4 shrink-0 text-indigo-600" />
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-sm font-medium text-gray-800">
                          {agent.agentName || agent.agentId}
                        </span>
                        <span className="block text-xs text-gray-400">
                          {formatTime(agent.latestChatTime)} · {agent.chatCount}{" "}
                          个会话
                        </span>
                      </span>
                    </button>
                    <button
                      type="button"
                      className="rounded-md p-1.5 text-gray-400 hover:bg-white hover:text-gray-700"
                      onClick={() =>
                        openConversation(agent.agentId, agent.agentName)
                      }
                      aria-label={`与 ${agent.agentName || agent.agentId} 新建对话`}
                    >
                      <Plus className="h-4 w-4" />
                    </button>
                  </div>

                  {isExpanded && (
                    <div className="bg-white py-1">
                      {loadingAgents.has(agent.agentId) ? (
                        <div className="flex items-center gap-2 px-10 py-3 text-xs text-gray-400">
                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                          加载会话...
                        </div>
                      ) : sessions.length === 0 ? (
                        <p className="px-10 py-3 text-xs text-gray-400">
                          暂无可查看的会话
                        </p>
                      ) : (
                        sessions.map((session) => (
                          <button
                            key={session.sessionId}
                            type="button"
                            onClick={() =>
                              openConversation(
                                agent.agentId,
                                agent.agentName,
                                session,
                              )
                            }
                            className={`flex w-full items-start gap-2 px-10 py-2 text-left hover:bg-indigo-50/60 ${
                              activeSessionId === session.sessionId
                                ? "bg-indigo-50"
                                : ""
                            }`}
                          >
                            <MessageCircle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-gray-400" />
                            <span className="min-w-0 flex-1">
                              <span className="block truncate text-xs text-gray-700">
                                {session.firstInput || "会话"}
                              </span>
                              <span className="mt-0.5 block text-xs text-gray-400">
                                {formatTime(
                                  session.updatedAt || session.createdAt,
                                )}
                              </span>
                            </span>
                          </button>
                        ))
                      )}
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>

        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-gray-200 bg-white px-3 py-2">
            <button
              type="button"
              className="rounded-md p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-40"
              disabled={loading || pageNumber <= 1}
              onClick={() => void load(pageNumber - 1)}
              aria-label="上一页"
            >
              <ChevronLeft className="h-4 w-4" />
            </button>
            <span className="text-xs text-gray-500">
              {pageNumber} / {totalPages}
            </span>
            <button
              type="button"
              className="rounded-md p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-40"
              disabled={loading || pageNumber >= totalPages}
              onClick={() => void load(pageNumber + 1)}
              aria-label="下一页"
            >
              <ChevronRight className="h-4 w-4" />
            </button>
          </div>
        )}
      </section>

      <div
        role="separator"
        aria-orientation="vertical"
        aria-label="拖拽调整历史列表宽度"
        className={`w-1.5 shrink-0 cursor-col-resize transition-colors hover:bg-indigo-100 ${
          resizing ? "bg-indigo-200" : "bg-white"
        }`}
        onMouseDown={(event) => {
          if (event.button !== 0) return;
          event.preventDefault();
          resizeStartX.current = event.clientX;
          resizeStartWidth.current = leftWidth;
          setResizing(true);
        }}
      />

      <section className="flex min-w-0 flex-1 flex-col bg-white">
        {workspaceId && activeAgentId ? (
          <AgentConversation
            key={`${workspaceId}:${activeAgentId}:${activeSessionId || "new"}`}
            workspaceId={workspaceId}
            agentId={activeAgentId}
            agentName={activeAgentName}
            variableValues={conversationVariables[variableScope] ?? {}}
            onVariableValuesChange={(values) =>
              setConversationVariables((current) => ({
                ...current,
                [variableScope]: values,
              }))
            }
            initialSessionId={activeSessionId || undefined}
            initialSession={
              selected?.sessionId === activeSessionId ? selected : null
            }
            onNewConversation={() =>
              openConversation(activeAgentId, activeAgentName)
            }
            onHistoryChange={(sessionId) =>
              void refreshConversationHistory(sessionId)
            }
          />
        ) : (
          <div className="flex flex-1 flex-col items-center justify-center px-6 text-center">
            <Archive className="mb-4 h-16 w-16 text-gray-200" />
            <h2 className="text-lg font-semibold text-gray-900">
              选择一个 Agent 或对话
            </h2>
            <p className="mt-2 text-sm text-gray-500">
              从左侧新建对话，或展开 Agent 继续历史会话
            </p>
          </div>
        )}
      </section>
    </div>
  );
};
