import { request } from "./client";
import type {
  CreateMcpParam,
  CreateMcpResult,
  InstallMcpMarketItemParam,
  InstallMcpMarketItemResult,
  ListMcpsParam,
  McpMarketItemResult,
  McpListItemResult,
  McpResult,
  McpToolListItemResult,
  SkillPageResult,
  SkillPageResultPageItems,
  SkillResult,
  SkillVersionResult,
  UpdateMcpParam,
} from "./dto/agentcore";
import type { AgentCorePageResult, ApiResponse } from "./dto/funagent";

/** Compatibility aliases; the API contracts are generated FunAgent DTOs. */
export type AgentCoreMcpServer = McpListItemResult;
export type AgentCoreSkillSummary = SkillPageResultPageItems;
export type AgentCoreMcpDetail = McpResult;
export type AgentCoreMcpTool = McpToolListItemResult;
export type AgentCoreSkillDetail = SkillResult;
export type AgentCoreSkillVersionDetail = SkillVersionResult;

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}${suffix}`;
}

export async function listAgentCoreMcpServers(
  workspaceId: string,
  filters: Pick<
    ListMcpsParam,
    "customTag" | "name" | "officialTag" | "searchType" | "usageActive"
  > = {},
): Promise<McpListItemResult[]> {
  const items: McpListItemResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (filters.customTag) query.set("customTag", filters.customTag);
    if (filters.name) query.set("name", filters.name);
    if (filters.officialTag) query.set("officialTag", filters.officialTag);
    if (filters.searchType) query.set("searchType", filters.searchType);
    if (filters.usageActive != null) {
      query.set("usageActive", String(filters.usageActive));
    }
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<McpListItemResult>>
    >(`${workspacePath(workspaceId, "/mcp-servers")}?${query}`);
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("MCP API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}

export async function listAgentCoreMcpMarketItems(
  workspaceId: string,
  filters: { officialTag?: string; keyword?: string; mcpType?: string } = {},
): Promise<McpMarketItemResult[]> {
  const items: McpMarketItemResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (filters.officialTag) query.set("officialTag", filters.officialTag);
    if (filters.keyword) query.set("keyword", filters.keyword);
    if (filters.mcpType) query.set("mcpType", filters.mcpType);
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<McpMarketItemResult>>
    >(`${workspacePath(workspaceId, "/mcp-market/items")}?${query}`);
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("MCP 市场 API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}

export async function getAgentCoreMcpMarketItem(
  workspaceId: string,
  marketItemId: string,
): Promise<McpMarketItemResult> {
  const raw = await request<ApiResponse<McpMarketItemResult>>(
    workspacePath(
      workspaceId,
      `/mcp-market/items/${encodeURIComponent(marketItemId)}`,
    ),
  );
  if (!raw.data) throw new Error("未找到知识库连接模板");
  return raw.data;
}

export async function getConfiguredMemoryMcpTemplate(
  workspaceId: string,
): Promise<McpMarketItemResult | null> {
  const raw = await request<ApiResponse<McpMarketItemResult | null>>(
    workspacePath(workspaceId, "/mcp-market/memory-template"),
  );
  return raw.data ?? null;
}

export async function installAgentCoreMcpMarketItem(
  workspaceId: string,
  marketItemId: string,
  templateVersion: string,
  body: InstallMcpMarketItemParam,
  clientToken?: string,
): Promise<InstallMcpMarketItemResult> {
  const query = new URLSearchParams({ templateVersion });
  if (clientToken) query.set("clientToken", clientToken);
  const raw = await request<ApiResponse<InstallMcpMarketItemResult>>(
    `${workspacePath(
      workspaceId,
      `/mcp-market/items/${encodeURIComponent(marketItemId)}/install`,
    )}?${query}`,
    { method: "POST", body },
  );
  if (!raw.data?.mcpServerId) {
    throw new Error("安装模板成功，但服务端未返回 MCP Server ID");
  }
  return raw.data;
}

export async function createAgentCoreMcpServer(
  workspaceId: string,
  body: CreateMcpParam,
  clientToken?: string,
): Promise<CreateMcpResult> {
  const query = new URLSearchParams();
  if (clientToken) query.set("clientToken", clientToken);
  const suffix = query.size > 0 ? `?${query}` : "";
  const raw = await request<ApiResponse<CreateMcpResult>>(
    `${workspacePath(workspaceId, "/mcp-servers")}${suffix}`,
    { method: "POST", body },
  );
  if (!raw.data) throw new Error("创建工具成功，但服务端未返回 MCP Server");
  return raw.data;
}

export async function getAgentCoreMcpServer(
  workspaceId: string,
  mcpServerId: string,
): Promise<McpResult> {
  const raw = await request<ApiResponse<McpResult>>(
    workspacePath(
      workspaceId,
      `/mcp-servers/${encodeURIComponent(mcpServerId)}`,
    ),
  );
  if (!raw.data?.mcpServerId) throw new Error("工具详情响应缺少资源 ID");
  return raw.data;
}

export async function updateAgentCoreMcpServer(
  workspaceId: string,
  mcpServerId: string,
  body: UpdateMcpParam,
  clientToken?: string,
): Promise<void> {
  const query = new URLSearchParams();
  if (clientToken) query.set("clientToken", clientToken);
  const suffix = query.size > 0 ? `?${query}` : "";
  await request<ApiResponse<never>>(
    `${workspacePath(
      workspaceId,
      `/mcp-servers/${encodeURIComponent(mcpServerId)}`,
    )}${suffix}`,
    { method: "PUT", body },
  );
}

export async function deleteAgentCoreMcpServer(
  workspaceId: string,
  mcpServerId: string,
): Promise<void> {
  await request<ApiResponse<never>>(
    workspacePath(
      workspaceId,
      `/mcp-servers/${encodeURIComponent(mcpServerId)}`,
    ),
    { method: "DELETE" },
  );
}

export async function listAgentCoreMcpTools(
  workspaceId: string,
  mcpServerId: string,
): Promise<McpToolListItemResult[]> {
  const items: McpToolListItemResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;
  do {
    const query = new URLSearchParams({ maxResults: "100" });
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<McpToolListItemResult>>
    >(
      `${workspacePath(
        workspaceId,
        `/mcp-servers/${encodeURIComponent(mcpServerId)}/tools`,
      )}?${query}`,
    );
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("MCP Tool API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);
  return items;
}

export async function listAgentCoreSkills(
  workspaceId: string,
): Promise<SkillPageResultPageItems[]> {
  const items: SkillPageResultPageItems[] = [];
  let pageNo = 1;
  while (true) {
    const query = new URLSearchParams({
      pageNo: String(pageNo),
      pageSize: "50",
    });
    const raw = await request<ApiResponse<SkillPageResult>>(
      `${workspacePath(workspaceId, "/skills")}?${query}`,
    );
    const pageItems = raw.data?.pageItems ?? [];
    items.push(...pageItems);
    const pagesAvailable = raw.data?.pagesAvailable ?? pageNo;
    // 授权过滤可能使当前页为空，仍需按上游页数继续查询。
    if (pageNo >= pagesAvailable) break;
    pageNo += 1;
  }
  return items;
}

export async function getAgentCoreSkill(
  workspaceId: string,
  skillName: string,
): Promise<SkillResult> {
  const raw = await request<ApiResponse<SkillResult>>(
    workspacePath(workspaceId, `/skills/${encodeURIComponent(skillName)}`),
  );
  if (!raw.data?.name) throw new Error("Skill 详情响应缺少名称");
  return raw.data;
}

export async function getAgentCoreSkillVersion(
  workspaceId: string,
  skillName: string,
  version: string,
): Promise<SkillVersionResult> {
  const raw = await request<ApiResponse<SkillVersionResult>>(
    workspacePath(
      workspaceId,
      `/skills/${encodeURIComponent(skillName)}/versions/${encodeURIComponent(version)}`,
    ),
  );
  if (!raw.data) throw new Error("Skill 版本详情为空");
  return raw.data;
}
