import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorMessage } from "../utils/errorMessage";
import type { WorkspaceListItemResult } from "../api/dto/agentcore/workspace/WorkspaceListItemResult";

export interface ResourceWorkspaceItem {
  id: string;
  name: string;
  regionId?: string;
  status?: string;
  createTime?: string;
  networkConfiguration?: WorkspaceListItemResult["networkConfiguration"];
}

interface WorkspacePage {
  items?: Array<{
    workspaceId?: string;
    name?: string;
    regionId?: string;
    status?: string;
    createTime?: string;
    networkConfiguration?: WorkspaceListItemResult["networkConfiguration"];
  }>;
  workspaces?: WorkspacePage["items"];
  nextToken?: string;
}

const unwrap = (raw: unknown): WorkspacePage => {
  if (!raw || typeof raw !== "object") return {};
  const outer = raw as { data?: unknown };
  const first = outer.data && typeof outer.data === "object" ? outer.data : raw;
  const nested = first as { data?: unknown };
  return (
    nested.data && typeof nested.data === "object" ? nested.data : first
  ) as WorkspacePage;
};

async function request(path: string): Promise<unknown> {
  const response = await adminFetch(apiUrl(path), { credentials: "include" });
  const body = await response.json().catch(() => null);
  redirectIfUnauthorized(body);
  if (!response.ok) {
    throw new Error(getServerErrorMessage(body, "工作空间加载失败，请重试"));
  }
  return body;
}

let cache: ResourceWorkspaceItem[] | null = null;
let cacheAt = 0;
let pending: Promise<ResourceWorkspaceItem[]> | null = null;
const CACHE_MS = 5_000;

/** 获取 AgentCore 工作空间目录。工作空间由 AgentCore 创建，FunAgent 只负责授权。 */
export async function listResourceWorkspaces(options?: {
  force?: boolean;
}): Promise<ResourceWorkspaceItem[]> {
  if (!options?.force && cache && Date.now() - cacheAt < CACHE_MS) return cache;
  if (pending) return pending;
  pending = (async () => {
    const result: ResourceWorkspaceItem[] = [];
    let nextToken: string | undefined;
    do {
      const query = new URLSearchParams({ maxResults: "100" });
      if (nextToken) query.set("nextToken", nextToken);
      const page = unwrap(
        await request(`/manage/resources/workspaces?${query}`),
      );
      for (const item of page.items ?? page.workspaces ?? []) {
        if (!item.workspaceId) continue;
        result.push({
          id: item.workspaceId,
          name: item.name?.trim() || item.workspaceId,
          regionId: item.regionId,
          status: item.status,
          createTime: item.createTime,
          networkConfiguration: item.networkConfiguration,
        });
      }
      nextToken = page.nextToken || undefined;
    } while (nextToken);
    return result;
  })();
  try {
    cache = await pending;
    cacheAt = Date.now();
    return cache;
  } finally {
    pending = null;
  }
}
