import { request } from "./client";
import type { AgentCoreAgentType } from "./agentCoreAgents";
import type { ApiResponse } from "./types";

export type ConfigurableAgentType = Exclude<AgentCoreAgentType, "ExternalAgent">;

export interface AgentNetworkOption {
  id: string;
  name: string;
  accessInternet: boolean;
  accessVpc: boolean;
}

export interface AgentSlsLoggingOption {
  id: string;
  name: string;
  project: string;
  logstore: string;
}

export interface AgentOssMountPoint {
  bucketName: string;
  path: string;
  mountPath: string;
  readOnly: boolean;
}

export interface AgentOssMountOption {
  id: string;
  name: string;
  mounts: AgentOssMountPoint[];
}

export interface AgenticFsMountPoint {
  server: string;
  path: string;
  mountPath: string;
  readOnly: boolean;
}

export interface AgenticFsMountOption {
  id: string;
  name: string;
  mounts: AgenticFsMountPoint[];
}

export interface AgentAdvancedSettings {
  workspaceId: string;
  agentType: ConfigurableAgentType;
  networkOptions: AgentNetworkOption[];
  loggingOptions: AgentSlsLoggingOption[];
  ossMountOptions: AgentOssMountOption[];
  agenticFsMountOptions: AgenticFsMountOption[];
}

const emptySettings = (
  workspaceId: string,
  agentType: ConfigurableAgentType,
): AgentAdvancedSettings => ({
  workspaceId,
  agentType,
  networkOptions: [],
  loggingOptions: [],
  ossMountOptions: [],
  agenticFsMountOptions: [],
});

export async function getAgentAdvancedSettings(
  workspaceId: string,
  agentType: ConfigurableAgentType,
): Promise<AgentAdvancedSettings> {
  const query = new URLSearchParams({ agentType });
  const raw = await request<ApiResponse<AgentAdvancedSettings>>(
    `/developer/workspaces/${encodeURIComponent(workspaceId)}/agent-settings?${query}`,
  );
  const data = raw?.data;
  if (!data) return emptySettings(workspaceId, agentType);
  return {
    workspaceId: data.workspaceId || workspaceId,
    agentType: data.agentType || agentType,
    networkOptions: data.networkOptions ?? [],
    loggingOptions: data.loggingOptions ?? [],
    ossMountOptions: data.ossMountOptions ?? [],
    agenticFsMountOptions: data.agenticFsMountOptions ?? [],
  };
}
