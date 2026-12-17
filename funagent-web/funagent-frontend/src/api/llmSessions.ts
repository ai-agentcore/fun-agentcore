import { getDeveloperBearerTokenIfPresent } from "../config/developerSession";
import { createAgentCoreChatStreamParser } from "../services/agentCoreChat";
import { request } from "./client";
import type { ApiResponse } from "./dto/funagent";

export interface LlmSessionMessage {
  role: "user" | "assistant" | "system" | "tool";
  content: string;
  startTime?: number;
  endTime?: number;
}

export interface LlmSessionResult {
  id: string;
  workspaceId: string;
  agentId: string;
  agentName?: string;
  sessionId: string;
  firstInput?: string;
  startTime?: number;
  endTime?: number;
  createdAt: number;
  updatedAt: number;
  messages: LlmSessionMessage[];
}

export interface LlmSessionPageResult {
  data: LlmSessionResult[];
  pageNumber: number;
  pageSize: number;
  total: number;
}

export interface AgentSessionSummaryResult {
  agentId: string;
  agentName?: string;
  chatCount: number;
  latestChatTime?: number;
}

export interface AgentSessionSummaryPageResult {
  data: AgentSessionSummaryResult[];
  pageNumber: number;
  pageSize: number;
  total: number;
}

export interface AgentChatRequest {
  agentId: string;
  runId: string;
  messages: LlmSessionMessage[];
  /** 本次调用的提示词变量覆盖值；留空使用 Agent 默认值。 */
  promptVariables?: Record<string, string>;
}

export interface AgentChatStreamCallbacks {
  onText?: (content: string) => void;
  onError?: (message: string) => void;
  onFinished?: () => void;
}

export async function listAgentSessionSummaries(
  workspaceId: string,
  pageNumber = 1,
  pageSize = 20,
): Promise<AgentSessionSummaryPageResult> {
  const query = new URLSearchParams({
    pageNumber: String(pageNumber),
    pageSize: String(pageSize),
  });
  const raw = await request<ApiResponse<AgentSessionSummaryPageResult>>(
    `${workspacePath(workspaceId, "/llm-sessions/agents")}?${query}`,
  );
  return (
    raw.data ?? {
      data: [],
      pageNumber,
      pageSize,
      total: 0,
    }
  );
}

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}${suffix}`;
}

export async function listLlmSessions(
  workspaceId: string,
  agentId: string,
  pageNumber = 1,
  pageSize = 100,
): Promise<LlmSessionPageResult> {
  const query = new URLSearchParams({
    agentId,
    pageNumber: String(pageNumber),
    pageSize: String(pageSize),
  });
  const raw = await request<ApiResponse<LlmSessionPageResult>>(
    `${workspacePath(workspaceId, "/llm-sessions")}?${query}`,
  );
  return (
    raw.data ?? {
      data: [],
      pageNumber,
      pageSize,
      total: 0,
    }
  );
}

export async function getLlmSession(
  workspaceId: string,
  sessionId: string,
): Promise<LlmSessionResult> {
  const raw = await request<ApiResponse<LlmSessionResult>>(
    workspacePath(
      workspaceId,
      `/llm-sessions/${encodeURIComponent(sessionId)}`,
    ),
  );
  if (!raw.data?.sessionId) throw new Error("会话详情响应缺少 sessionId");
  return raw.data;
}

function authHeaders(): Record<string, string> {
  const token = getDeveloperBearerTokenIfPresent();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

async function responseError(
  response: Response,
  fallback: string,
): Promise<Error> {
  const text = await response.text();
  try {
    const parsed = JSON.parse(text) as {
      message?: string;
      detail?: string;
      error?: string | { message?: string };
    };
    const message =
      (typeof parsed.error === "object"
        ? parsed.error.message
        : parsed.error) ||
      parsed.message ||
      parsed.detail ||
      fallback;
    return new Error(message);
  } catch {
    return new Error(text.trim().slice(0, 500) || fallback);
  }
}

export async function streamLlmSessionChat(
  workspaceId: string,
  sessionId: string,
  body: AgentChatRequest,
  signal: AbortSignal,
  callbacks: AgentChatStreamCallbacks,
): Promise<void> {
  const response = await fetch(
    `${__API_BASE_URL__}${workspacePath(
      workspaceId,
      `/llm-sessions/${encodeURIComponent(sessionId)}/chat`,
    )}`,
    {
      method: "POST",
      credentials: "include",
      headers: {
        "Content-Type": "application/json",
        Accept: "text/event-stream",
        ...authHeaders(),
      },
      body: JSON.stringify(body),
      signal,
    },
  );
  if (!response.ok) {
    throw await responseError(
      response,
      `Agent 调用失败（HTTP ${response.status}）`,
    );
  }
  if (!response.body) throw new Error("Agent 返回的响应流不可读取");

  const parser = createAgentCoreChatStreamParser(callbacks);
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  try {
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      const text = decoder.decode(value, { stream: true });
      if (text) parser.push(text);
    }
    const tail = decoder.decode();
    if (tail) parser.push(tail);
    parser.finish();
  } finally {
    reader.releaseLock();
  }
}

export async function stopLlmSessionChat(
  workspaceId: string,
  sessionId: string,
  runId: string,
): Promise<void> {
  await request<ApiResponse<never>>(
    workspacePath(
      workspaceId,
      `/llm-sessions/${encodeURIComponent(sessionId)}/runs/${encodeURIComponent(runId)}/stop`,
    ),
    { method: "POST" },
  );
}
