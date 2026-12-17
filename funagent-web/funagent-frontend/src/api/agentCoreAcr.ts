import { request } from "./client";
import type { ApiResponse } from "./dto/funagent";

export interface AgentCoreAcrInstance {
  instanceId?: string;
  instanceName?: string;
  instanceStatus?: string;
}

export interface AgentCoreAcrRepository {
  repoId?: string;
  repoNamespace?: string;
  repoName?: string;
  repoType?: string;
  repoDomain?: string;
}

export interface AgentCoreAcrImageTag {
  tag?: string;
  imageSize?: number;
  digest?: string;
  imageUpdate?: string;
}

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}/acr${suffix}`;
}

export async function listAgentCoreAcrInstances(
  workspaceId: string,
): Promise<AgentCoreAcrInstance[]> {
  const raw = await request<ApiResponse<AgentCoreAcrInstance[]>>(
    workspacePath(workspaceId, "/instances"),
  );
  return raw.data ?? [];
}

export async function listAgentCoreAcrRepositories(
  workspaceId: string,
  params: { instanceType: "personal" | "enterprise"; instanceId?: string },
): Promise<AgentCoreAcrRepository[]> {
  const query = new URLSearchParams({ instanceType: params.instanceType });
  if (params.instanceId) query.set("instanceId", params.instanceId);
  const raw = await request<ApiResponse<AgentCoreAcrRepository[]>>(
    `${workspacePath(workspaceId, "/repositories")}?${query}`,
  );
  return raw.data ?? [];
}

export async function listAgentCoreAcrImageTags(
  workspaceId: string,
  params: {
    instanceType: "personal" | "enterprise";
    instanceId?: string;
    repoId?: string;
    repoNamespace?: string;
    repoName?: string;
  },
): Promise<AgentCoreAcrImageTag[]> {
  const query = new URLSearchParams({ instanceType: params.instanceType });
  if (params.instanceId) query.set("instanceId", params.instanceId);
  if (params.repoId) query.set("repoId", params.repoId);
  if (params.repoNamespace) query.set("repoNamespace", params.repoNamespace);
  if (params.repoName) query.set("repoName", params.repoName);
  const raw = await request<ApiResponse<AgentCoreAcrImageTag[]>>(
    `${workspacePath(workspaceId, "/tags")}?${query}`,
  );
  return raw.data ?? [];
}
