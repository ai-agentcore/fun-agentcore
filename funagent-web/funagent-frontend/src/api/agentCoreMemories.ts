import { request } from "./client";
import type {
  AddMemoriesParam,
  AddMemoriesResult,
  CreateMemoryStoreParam,
  CreateMemoryStoreResult,
  ListMemoriesParam,
  InstallMcpMarketItemResult,
  MemoryListItemResult,
  MemoryResultScope,
  MemoryStoreListItemResult,
  MemoryStoreResult,
  SearchMemoriesParam,
  SearchMemoriesResult,
  SearchMemoriesResultMemories,
  UpdateMemoryParam,
  UpdateMemoryResult,
} from "./dto/agentcore";
import type { AgentCorePageResult, ApiResponse } from "./dto/funagent";

/** Compatibility aliases; the API contracts are generated FunAgent DTOs. */
export type AgentCoreMemoryStore = MemoryStoreListItemResult & {
  memoryStoreName: string;
};
export type AgentCoreMemoryScope = MemoryResultScope;
export type AgentCoreMemory = MemoryListItemResult & { memoryId: string };
export type AddAgentCoreMemoryInput = AddMemoriesParam;
export type SearchAgentCoreMemoriesInput = SearchMemoriesParam;
export type AgentCoreMemorySearchResult = SearchMemoriesResultMemories & {
  memory: AgentCoreMemory;
};

function storePath(workspaceId: string, suffix = ""): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}/memorystores${suffix}`;
}

async function listAll<T>(path: string): Promise<T[]> {
  const items: T[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<ApiResponse<AgentCorePageResult<T>>>(
      `${path}?${query}`,
    );
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("Memory API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}

export function listAgentCoreMemoryStores(
  workspaceId: string,
): Promise<AgentCoreMemoryStore[]> {
  return listAll<MemoryStoreListItemResult>(storePath(workspaceId)).then(
    (items) => items.filter(hasMemoryStoreIdentity),
  );
}

export async function createAgentCoreMemoryStore(
  workspaceId: string,
  input: CreateMemoryStoreParam,
): Promise<CreateMemoryStoreResult> {
  const raw = await request<ApiResponse<CreateMemoryStoreResult>>(
    storePath(workspaceId),
    { method: "POST", body: input },
  );
  if (!raw.data?.memoryStoreName) {
    throw new Error("创建记忆成功，但服务端未返回记忆名称");
  }
  return raw.data;
}

export async function getAgentCoreMemoryStore(
  workspaceId: string,
  memoryStoreName: string,
): Promise<AgentCoreMemoryStore> {
  const raw = await request<ApiResponse<MemoryStoreResult>>(
    storePath(workspaceId, `/${encodeURIComponent(memoryStoreName)}`),
  );
  if (!raw.data?.memoryStoreName) throw new Error("记忆详情为空");
  return { ...raw.data, memoryStoreName: raw.data.memoryStoreName };
}

export async function deleteAgentCoreMemoryStore(
  workspaceId: string,
  memoryStoreName: string,
): Promise<void> {
  await request<ApiResponse<never>>(
    storePath(workspaceId, `/${encodeURIComponent(memoryStoreName)}`),
    { method: "DELETE" },
  );
}

export async function startAgentCoreMemoryMcp(
  workspaceId: string,
  memoryStoreName: string,
  clientToken?: string,
): Promise<InstallMcpMarketItemResult> {
  const query = new URLSearchParams();
  if (clientToken) query.set("clientToken", clientToken);
  const suffix = query.size > 0 ? `?${query}` : "";
  const raw = await request<ApiResponse<InstallMcpMarketItemResult>>(
    `${storePath(
      workspaceId,
      `/${encodeURIComponent(memoryStoreName)}/mcp`,
    )}${suffix}`,
    { method: "POST" },
  );
  if (!raw.data?.mcpServerId) {
    throw new Error("启动记忆 MCP 成功，但服务端未返回 MCP Server ID");
  }
  return raw.data;
}

export async function listAgentCoreMemories(
  workspaceId: string,
  memoryStoreName: string,
  scope?: MemoryResultScope,
): Promise<AgentCoreMemory[]> {
  const path = storePath(
    workspaceId,
    `/${encodeURIComponent(memoryStoreName)}/memories`,
  );
  const scopeQuery = new URLSearchParams();
  if (scope?.userId) scopeQuery.set("userId", scope.userId);
  if (scope?.agentId) scopeQuery.set("agentId", scope.agentId);
  if (scope?.sessionId) scopeQuery.set("sessionId", scope.sessionId);

  const items: MemoryListItemResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams(scopeQuery);
    query.set("maxResults", "100");
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<MemoryListItemResult>>
    >(`${path}?${query}`);
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("Memory 列表返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items.filter(hasMemoryIdentity);
}

export async function addAgentCoreMemory(
  workspaceId: string,
  memoryStoreName: string,
  input: AddMemoriesParam,
): Promise<AddMemoriesResult> {
  const raw = await request<ApiResponse<AddMemoriesResult>>(
    storePath(workspaceId, `/${encodeURIComponent(memoryStoreName)}/memories`),
    { method: "POST", body: input },
  );
  return raw.data ?? {};
}

export async function updateAgentCoreMemory(
  workspaceId: string,
  memoryStoreName: string,
  memoryId: string,
  input: UpdateMemoryParam,
): Promise<UpdateMemoryResult> {
  const raw = await request<ApiResponse<UpdateMemoryResult>>(
    storePath(
      workspaceId,
      `/${encodeURIComponent(memoryStoreName)}/memories/${encodeURIComponent(memoryId)}`,
    ),
    { method: "PUT", body: input },
  );
  if (!raw.data?.memoryId) throw new Error("更新 Memory 后服务端未返回详情");
  return raw.data;
}

export async function deleteAgentCoreMemory(
  workspaceId: string,
  memoryStoreName: string,
  memoryId: string,
): Promise<void> {
  await request<ApiResponse<never>>(
    storePath(
      workspaceId,
      `/${encodeURIComponent(memoryStoreName)}/memories/${encodeURIComponent(memoryId)}`,
    ),
    { method: "DELETE" },
  );
}

export async function searchAgentCoreMemories(
  workspaceId: string,
  memoryStoreName: string,
  input: SearchMemoriesParam,
): Promise<AgentCoreMemorySearchResult[]> {
  const raw = await request<ApiResponse<SearchMemoriesResult>>(
    storePath(
      workspaceId,
      `/${encodeURIComponent(memoryStoreName)}/memories/search`,
    ),
    { method: "POST", body: input },
  );
  return (raw.data?.memories ?? []).filter(hasSearchMemoryIdentity);
}

function hasMemoryStoreIdentity(
  item: MemoryStoreListItemResult | MemoryStoreResult,
): item is AgentCoreMemoryStore {
  return Boolean(item.memoryStoreName);
}

function hasMemoryIdentity(
  item: MemoryListItemResult,
): item is AgentCoreMemory {
  return Boolean(item.memoryId);
}

function hasSearchMemoryIdentity(
  item: SearchMemoriesResultMemories,
): item is AgentCoreMemorySearchResult {
  return Boolean(item.memory?.memoryId);
}
