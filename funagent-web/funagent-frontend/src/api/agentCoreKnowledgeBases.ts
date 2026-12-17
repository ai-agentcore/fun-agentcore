import { request } from "./client";
import type {
  AgentCorePageResult,
  ApiResponse,
  KnowledgeBaseConnectionResult,
  ListKnowledgeBaseConnectionsParam,
} from "./dto/funagent";

function workspacePath(workspaceId: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}/knowledge-base-connections`;
}

export async function listAgentCoreKnowledgeBaseConnections(
  workspaceId: string,
  filters: Pick<
    ListKnowledgeBaseConnectionsParam,
    "name" | "searchType" | "customTag"
  > = {},
): Promise<KnowledgeBaseConnectionResult[]> {
  const items: KnowledgeBaseConnectionResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (filters.name) query.set("name", filters.name);
    if (filters.searchType) query.set("searchType", filters.searchType);
    if (filters.customTag) query.set("customTag", filters.customTag);
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<KnowledgeBaseConnectionResult>>
    >(`${workspacePath(workspaceId)}?${query}`);
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("知识库 API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}
