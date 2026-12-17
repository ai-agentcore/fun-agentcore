import { request } from "./client";
import type {
  ModelConnectionListItemResult,
  ModelListItemResult,
} from "./dto/agentcore";
import type { AgentCorePageResult, ApiResponse } from "./dto/funagent";

/** Compatibility aliases; the API contracts are generated FunAgent DTOs. */
export type AgentCoreModelConnection = ModelConnectionListItemResult & {
  connectionId: string;
  name: string;
};
export type AgentCoreModel = ModelListItemResult & {
  modelId: string;
  connectionId: string;
  modelName: string;
};

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}${suffix}`;
}

async function listAll<T>(workspaceId: string, suffix: string): Promise<T[]> {
  const items: T[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<ApiResponse<AgentCorePageResult<T>>>(
      `${workspacePath(workspaceId, suffix)}?${query}`,
    );
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("模型资源 API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}

function hasModelConnectionIdentity(
  item: ModelConnectionListItemResult,
): item is AgentCoreModelConnection {
  return Boolean(item.connectionId && item.name);
}

function hasModelIdentity(item: ModelListItemResult): item is AgentCoreModel {
  return Boolean(item.modelId && item.connectionId && item.modelName);
}

export async function listAgentCoreModelConnections(
  workspaceId: string,
): Promise<AgentCoreModelConnection[]> {
  const items = await listAll<ModelConnectionListItemResult>(
    workspaceId,
    "/model-connections",
  );
  return items.filter(hasModelConnectionIdentity);
}

export async function listAgentCoreModels(
  workspaceId: string,
): Promise<AgentCoreModel[]> {
  const items = await listAll<ModelListItemResult>(workspaceId, "/models");
  return items.filter(hasModelIdentity);
}
