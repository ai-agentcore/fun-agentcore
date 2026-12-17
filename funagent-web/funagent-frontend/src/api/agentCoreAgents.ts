import { request } from "./client";
import type {
  CreateCustomAgentParam,
  CreateCustomAgentParamLogging,
  CreateCustomAgentResult,
  CreateExternalAgentParam,
  CreateExternalAgentResult,
  CreateManagedAgentParam,
  CreateManagedAgentResult,
  CreateManagedAgentParamAgenticFsMounts,
  CreateManagedAgentParamNetwork,
  CreateManagedAgentParamOssMounts,
  CreateManagedAgentParamRuntime,
  CustomAgentResult,
  ExternalAgentResult,
  ManagedAgentResult,
  UpdateCustomAgentParam,
  UpdateCustomAgentResult,
  UpdateManagedAgentParam,
  UpdateManagedAgentResult,
} from "./dto/agentcore";
import type {
  AgentCorePageResult,
  AgentSummaryResult,
  AgentType,
  ApiResponse,
} from "./dto/funagent";

/** Compatibility names used by current pages; shapes come from FunAgent DTOs. */
export type AgentCoreAgentType = AgentType;
export type AgentCoreAgentSummary = AgentSummaryResult & {
  agentId: string;
  type: AgentType;
  name: string;
};

export type AgentCoreAgentDetail =
  | (ManagedAgentResult & { type: "ManagedAgent" })
  | (CustomAgentResult & { type: "CustomAgent" })
  | (ExternalAgentResult & { type: "ExternalAgent" });

export type AgentCoreRuntimeConfigInput = CreateManagedAgentParamRuntime;
export type AgentCoreNetworkInput = CreateManagedAgentParamNetwork;
export type AgentCoreOssMountInput = CreateManagedAgentParamOssMounts;
export type AgentCoreAgenticFsMountInput =
  CreateManagedAgentParamAgenticFsMounts;
export type AgentCoreLoggingInput = CreateCustomAgentParamLogging;

export type AgentCoreAdvancedConfigurationInput = Pick<
  CreateManagedAgentParam,
  "network" | "ossMounts" | "agenticFsMounts"
> & {
  logging?: CreateCustomAgentParamLogging;
};

const TYPE_PATH: Record<AgentType, string> = {
  ManagedAgent: "managed-agents",
  CustomAgent: "custom-agents",
  ExternalAgent: "external-agents",
};

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}${suffix}`;
}

function isAgentSummary(
  item: AgentSummaryResult,
): item is AgentCoreAgentSummary {
  return Boolean(item.agentId && item.type && item.name);
}

/** Query the FunAgent aggregate endpoint for all three Agent types. */
export async function listAgentCoreAgents(
  workspaceId: string,
): Promise<AgentCoreAgentSummary[]> {
  const raw = await request<
    ApiResponse<AgentCorePageResult<AgentSummaryResult>>
  >(workspacePath(workspaceId, "/agents"));
  return (raw.data?.items ?? []).filter(isAgentSummary);
}

export async function getAgentCoreAgent(
  workspaceId: string,
  type: AgentType,
  agentId: string,
): Promise<AgentCoreAgentDetail> {
  const path = workspacePath(
    workspaceId,
    `/${TYPE_PATH[type]}/${encodeURIComponent(agentId)}`,
  );
  if (type === "ManagedAgent") {
    const raw = await request<ApiResponse<ManagedAgentResult>>(path);
    if (!raw.data?.agentId) throw new Error("Agent 详情响应缺少 agentId");
    return { ...raw.data, type };
  }
  if (type === "CustomAgent") {
    const raw = await request<ApiResponse<CustomAgentResult>>(path);
    if (!raw.data?.agentId) throw new Error("Agent 详情响应缺少 agentId");
    return { ...raw.data, type };
  }
  const raw = await request<ApiResponse<ExternalAgentResult>>(path);
  if (!raw.data?.agentId) throw new Error("Agent 详情响应缺少 agentId");
  return { ...raw.data, type };
}

export async function deleteAgentCoreAgent(
  workspaceId: string,
  type: AgentType,
  agentId: string,
): Promise<void> {
  await request<ApiResponse<never>>(
    workspacePath(
      workspaceId,
      `/${TYPE_PATH[type]}/${encodeURIComponent(agentId)}`,
    ),
    { method: "DELETE" },
  );
}

export async function updateManagedAgent(
  workspaceId: string,
  agentId: string,
  body: UpdateManagedAgentParam,
  clientToken?: string,
): Promise<UpdateManagedAgentResult> {
  const query = new URLSearchParams();
  if (clientToken) query.set("clientToken", clientToken);
  const suffix = query.size > 0 ? `?${query}` : "";
  const raw = await request<ApiResponse<UpdateManagedAgentResult>>(
    `${workspacePath(
      workspaceId,
      `/managed-agents/${encodeURIComponent(agentId)}`,
    )}${suffix}`,
    { method: "PATCH", body },
  );
  if (!raw.data) throw new Error("更新 Agent 成功，但服务端未返回详情");
  return raw.data;
}

export async function updateCustomAgent(
  workspaceId: string,
  agentId: string,
  body: UpdateCustomAgentParam,
  clientToken?: string,
): Promise<UpdateCustomAgentResult> {
  const query = new URLSearchParams();
  if (clientToken) query.set("clientToken", clientToken);
  const suffix = query.size > 0 ? `?${query}` : "";
  const raw = await request<ApiResponse<UpdateCustomAgentResult>>(
    `${workspacePath(
      workspaceId,
      `/custom-agents/${encodeURIComponent(agentId)}`,
    )}${suffix}`,
    { method: "PATCH", body },
  );
  if (!raw.data) throw new Error("更新 Agent 成功，但服务端未返回详情");
  return raw.data;
}

export async function createManagedAgent(
  workspaceId: string,
  body: CreateManagedAgentParam,
): Promise<CreateManagedAgentResult> {
  const raw = await request<ApiResponse<CreateManagedAgentResult>>(
    workspacePath(workspaceId, "/managed-agents"),
    { method: "POST", body },
  );
  if (!raw.data?.agentId) {
    throw new Error("创建 ManagedAgent 成功，但服务端未返回 agentId");
  }
  return raw.data;
}

export async function createCustomAgent(
  workspaceId: string,
  body: CreateCustomAgentParam,
): Promise<CreateCustomAgentResult> {
  const raw = await request<ApiResponse<CreateCustomAgentResult>>(
    workspacePath(workspaceId, "/custom-agents"),
    { method: "POST", body },
  );
  if (!raw.data?.agentId) {
    throw new Error("创建 CustomAgent 成功，但服务端未返回 agentId");
  }
  return raw.data;
}

export async function createExternalAgent(
  workspaceId: string,
  body: CreateExternalAgentParam,
): Promise<CreateExternalAgentResult> {
  const raw = await request<ApiResponse<CreateExternalAgentResult>>(
    workspacePath(workspaceId, "/external-agents"),
    { method: "POST", body },
  );
  if (!raw.data?.agentId) {
    throw new Error("创建 ExternalAgent 成功，但服务端未返回 agentId");
  }
  return raw.data;
}
