import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  Bot,
  Loader2,
  Plus,
  Send,
  Square,
  User,
  SlidersHorizontal,
} from "lucide-react";
import { PromptVariableValuesDialog } from "./PromptVariableValuesDialog";
import {
  getLlmSession,
  stopLlmSessionChat,
  streamLlmSessionChat,
  type LlmSessionMessage,
  type LlmSessionResult,
} from "../api/llmSessions";
import { Button } from "./ui/button";
import { AgentInvocationAddress } from "./AgentInvocationAddress";
import { IntegrationExampleModal } from "./IntegrationExampleModal";
import { useAgentInvocationEndpoint } from "../hooks/useAgentInvocationEndpoint";
import { buildAgentIntegrationExampleCurl } from "../utils/agentIntegrationExample";

interface ChatMessage extends LlmSessionMessage {
  id: string;
  role: "user" | "assistant";
  state: "complete" | "streaming" | "stopped" | "error";
  error?: string;
}

interface AgentConversationProps {
  workspaceId: string;
  agentId: string;
  agentName?: string;
  initialSessionId?: string;
  initialSession?: LlmSessionResult | null;
  variableValues: Record<string, string>;
  onVariableValuesChange: (values: Record<string, string>) => void;
  onNewConversation: () => void;
  onHistoryChange: (sessionId: string) => void;
}

function createClientId(prefix: string): string {
  if (typeof crypto !== "undefined" && "randomUUID" in crypto) {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

function toChatMessages(session?: LlmSessionResult | null): ChatMessage[] {
  return (session?.messages ?? [])
    .filter(
      (
        message,
      ): message is LlmSessionMessage & { role: "user" | "assistant" } =>
        message.role === "user" || message.role === "assistant",
    )
    .map((message, index) => ({
      ...message,
      id: `${session?.sessionId ?? "session"}-${index}`,
      state: "complete" as const,
    }));
}

function updateMessage(
  messages: ChatMessage[],
  messageId: string,
  update: Partial<ChatMessage>,
): ChatMessage[] {
  return messages.map((message) =>
    message.id === messageId ? { ...message, ...update } : message,
  );
}

export const AgentConversation: React.FC<AgentConversationProps> = ({
  workspaceId,
  agentId,
  agentName,
  initialSessionId,
  initialSession,
  onNewConversation,
  onHistoryChange,
  variableValues,
  onVariableValuesChange,
}) => {
  const [sessionId] = useState(
    () => initialSessionId || createClientId("thread"),
  );
  const [messages, setMessages] = useState<ChatMessage[]>(() =>
    initialSession?.sessionId === initialSessionId
      ? toChatMessages(initialSession)
      : [],
  );
  const [draft, setDraft] = useState("");
  const [loading, setLoading] = useState(
    Boolean(initialSessionId && !initialSession),
  );
  const [loadError, setLoadError] = useState<string | null>(null);
  const [running, setRunning] = useState(false);
  const [stopping, setStopping] = useState(false);
  const [isIntegrationExampleOpen, setIsIntegrationExampleOpen] =
    useState(false);
  const [exampleRunId, setExampleRunId] = useState("");
  const [variablesOpen, setVariablesOpen] = useState(false);
  const invocation = useAgentInvocationEndpoint(workspaceId, agentId);
  const abortControllerRef = useRef<AbortController | null>(null);
  const activeRunIdRef = useRef<string | null>(null);
  const messagesEndRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => () => abortControllerRef.current?.abort(), []);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages]);

  useEffect(() => {
    if (!initialSessionId || initialSession?.sessionId === initialSessionId) {
      setMessages(toChatMessages(initialSession));
      setLoading(false);
      setLoadError(null);
      return;
    }
    let cancelled = false;
    setLoading(true);
    setLoadError(null);
    getLlmSession(workspaceId, initialSessionId)
      .then((session) => {
        if (cancelled) return;
        if (session.agentId !== agentId) {
          throw new Error("会话与当前 Agent 不匹配");
        }
        setMessages(toChatMessages(session));
      })
      .catch((reason) => {
        if (!cancelled) {
          setLoadError(
            reason instanceof Error ? reason.message : "加载会话失败",
          );
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [agentId, initialSession, initialSessionId, workspaceId]);

  const completedHistory = useMemo<LlmSessionMessage[]>(
    () =>
      messages
        .filter(
          (message) =>
            message.content.trim() &&
            message.state !== "error" &&
            message.state !== "streaming",
        )
        .map(({ role, content, startTime, endTime }) => ({
          role,
          content,
          startTime,
          endTime,
        })),
    [messages],
  );

  const send = async () => {
    const content = draft.trim();
    if (!content || running) return;
    const now = Date.now();
    const userMessage: ChatMessage = {
      id: createClientId("message"),
      role: "user",
      content,
      state: "complete",
      startTime: now,
      endTime: now,
    };
    const assistantId = createClientId("message");
    const assistantMessage: ChatMessage = {
      id: assistantId,
      role: "assistant",
      content: "",
      state: "streaming",
    };
    const runId = createClientId("run");
    const controller = new AbortController();
    const requestMessages: LlmSessionMessage[] = [
      ...completedHistory,
      {
        role: "user",
        content,
        startTime: now,
        endTime: now,
      },
    ];
    let protocolError = "";

    abortControllerRef.current = controller;
    activeRunIdRef.current = runId;
    setMessages((current) => [...current, userMessage, assistantMessage]);
    setDraft("");
    setRunning(true);

    try {
      await streamLlmSessionChat(
        workspaceId,
        sessionId,
        {
          agentId,
          runId,
          messages: requestMessages,
          promptVariables: Object.fromEntries(
            (invocation.promptVariables ?? [])
              .filter(
                (variable) =>
                  variable.name && variableValues[variable.name]?.trim(),
              )
              .map((variable) => [
                variable.name!,
                variableValues[variable.name!],
              ]),
          ),
        },
        controller.signal,
        {
          onText: (nextContent) => {
            setMessages((current) =>
              updateMessage(current, assistantId, { content: nextContent }),
            );
          },
          onError: (message) => {
            protocolError = message;
          },
        },
      );
      if (protocolError) throw new Error(protocolError);
      if (!controller.signal.aborted) {
        setMessages((current) =>
          updateMessage(current, assistantId, {
            state: "complete",
            endTime: Date.now(),
          }),
        );
      }
    } catch (reason) {
      if (controller.signal.aborted) {
        setMessages((current) =>
          updateMessage(current, assistantId, { state: "stopped" }),
        );
      } else {
        setMessages((current) =>
          updateMessage(current, assistantId, {
            state: "error",
            error:
              reason instanceof Error ? reason.message : "对话请求失败，请重试",
          }),
        );
      }
    } finally {
      abortControllerRef.current = null;
      activeRunIdRef.current = null;
      setRunning(false);
      setStopping(false);
      onHistoryChange(sessionId);
    }
  };

  const stop = async () => {
    const runId = activeRunIdRef.current;
    if (!runId || stopping) return;
    setStopping(true);
    try {
      await stopLlmSessionChat(workspaceId, sessionId, runId);
      abortControllerRef.current?.abort();
    } catch (reason) {
      setStopping(false);
      setMessages((current) => [
        ...current,
        {
          id: createClientId("message"),
          role: "assistant",
          content: "",
          state: "error",
          error:
            reason instanceof Error ? reason.message : "停止生成失败，请重试",
        },
      ]);
    }
  };

  return (
    <div className="flex min-h-0 flex-1 flex-col bg-white">
      <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2 min-w-0">
            <h2 className="truncate text-base font-semibold text-gray-900">
              {agentName || "Agent"}
            </h2>
            <button
              type="button"
              onClick={() => {
                setExampleRunId(createClientId("run"));
                setIsIntegrationExampleOpen(true);
              }}
              disabled={
                invocation.loading ||
                Boolean(invocation.error) ||
                !invocation.aguiUrl
              }
              className="text-xs px-2 py-1 border border-gray-200 rounded-md bg-white hover:bg-gray-50 text-gray-700 transition-colors shrink-0 disabled:opacity-50 disabled:pointer-events-none disabled:cursor-not-allowed"
            >
              集成示例
            </button>
          </div>
          <p className="mt-1 text-xs text-gray-500">
            {initialSessionId ? "继续历史会话" : "新会话"}
          </p>
        </div>
        <div className="flex items-center gap-2">
          {Boolean(invocation.promptVariables?.length) && (
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={running}
              onClick={() => setVariablesOpen(true)}
            >
              <SlidersHorizontal className="mr-1.5 h-4 w-4" />
              提示词变量
            </Button>
          )}
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={running}
            onClick={onNewConversation}
          >
            <Plus className="mr-1.5 h-4 w-4" />
            新对话
          </Button>
        </div>
      </div>

      <AgentInvocationAddress
        url={invocation.publicUrl}
        loading={invocation.loading}
        error={invocation.error}
        onRetry={() => void invocation.reload()}
      />

      <div className="min-h-0 flex-1 overflow-y-auto px-6 py-8">
        {loading ? (
          <div className="flex h-full items-center justify-center gap-2 text-sm text-gray-500">
            <Loader2 className="h-4 w-4 animate-spin" />
            正在加载会话...
          </div>
        ) : loadError ? (
          <div className="flex h-full items-center justify-center text-sm text-red-600">
            {loadError}
          </div>
        ) : messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center">
            <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-indigo-100 to-violet-100">
              <Bot className="h-8 w-8 text-indigo-600" />
            </div>
            <h3 className="text-lg font-semibold text-gray-900">
              开始与 {agentName || "Agent"} 对话
            </h3>
            <p className="mt-2 text-sm text-gray-500">
              首次发送消息后，会话会保存到当前工作空间
            </p>
          </div>
        ) : (
          <div className="mx-auto max-w-3xl space-y-6">
            {messages.map((message) => {
              const isUser = message.role === "user";
              return (
                <div
                  key={message.id}
                  className={`flex gap-3 ${isUser ? "justify-end" : "justify-start"}`}
                >
                  {!isUser && (
                    <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-indigo-100">
                      <Bot className="h-4 w-4 text-indigo-700" />
                    </div>
                  )}
                  <div
                    className={`max-w-[80%] rounded-2xl px-4 py-3 text-sm leading-6 ${
                      isUser
                        ? "rounded-tr-md bg-gray-900 text-white"
                        : "rounded-tl-md border border-gray-100 bg-gray-50 text-gray-800"
                    }`}
                  >
                    {message.content ? (
                      <p className="whitespace-pre-wrap break-words">
                        {message.content}
                      </p>
                    ) : message.state === "streaming" ? (
                      <span className="flex items-center gap-2 text-gray-500">
                        <Loader2 className="h-4 w-4 animate-spin" />
                        正在思考...
                      </span>
                    ) : null}
                    {message.state === "stopped" && (
                      <p className="mt-1 text-xs text-gray-500">已停止生成</p>
                    )}
                    {message.error && (
                      <p className="text-red-600">{message.error}</p>
                    )}
                  </div>
                  {isUser && (
                    <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-gray-900">
                      <User className="h-4 w-4 text-white" />
                    </div>
                  )}
                </div>
              );
            })}
            <div ref={messagesEndRef} />
          </div>
        )}
      </div>

      <div className="border-t border-gray-100 bg-white px-6 py-4">
        <div className="mx-auto flex max-w-3xl items-end gap-3 rounded-2xl border border-gray-200 p-2 shadow-sm focus-within:border-indigo-300 focus-within:ring-2 focus-within:ring-indigo-100">
          <textarea
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            onKeyDown={(event) => {
              if (
                event.key === "Enter" &&
                !event.shiftKey &&
                !event.nativeEvent.isComposing
              ) {
                event.preventDefault();
                void send();
              }
            }}
            maxLength={32768}
            rows={1}
            disabled={running || loading || Boolean(loadError)}
            placeholder={running ? "Agent 正在回复..." : "输入消息"}
            className="max-h-40 min-h-10 flex-1 resize-none border-0 bg-transparent px-3 py-2 text-sm outline-none placeholder:text-gray-400 disabled:cursor-not-allowed"
            aria-label="消息内容"
          />
          {running ? (
            <Button
              type="button"
              size="icon"
              variant="outline"
              className="h-10 w-10 shrink-0 rounded-xl"
              disabled={stopping}
              onClick={() => void stop()}
              aria-label="停止生成"
            >
              {stopping ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Square className="h-4 w-4 fill-current" />
              )}
            </Button>
          ) : (
            <Button
              type="button"
              size="icon"
              className="h-10 w-10 shrink-0 rounded-xl bg-gray-900 text-white hover:bg-gray-800"
              disabled={!draft.trim() || loading || Boolean(loadError)}
              onClick={() => void send()}
              aria-label="发送消息"
            >
              <Send className="h-4 w-4" />
            </Button>
          )}
        </div>
      </div>
      {variablesOpen && (
        <PromptVariableValuesDialog
          variables={invocation.promptVariables ?? []}
          values={variableValues}
          onSave={onVariableValuesChange}
          onClose={() => setVariablesOpen(false)}
        />
      )}
      <IntegrationExampleModal
        isOpen={isIntegrationExampleOpen}
        onClose={() => setIsIntegrationExampleOpen(false)}
        curlExample={buildAgentIntegrationExampleCurl(
          invocation.aguiUrl,
          sessionId,
          exampleRunId,
          invocation.sessionHeaderName,
        )}
      />
    </div>
  );
};
