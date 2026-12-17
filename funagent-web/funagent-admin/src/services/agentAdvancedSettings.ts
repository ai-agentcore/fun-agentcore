import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorMessage } from "../utils/errorMessage";

export type ConfigurableAgentType = "ManagedAgent" | "CustomAgent";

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

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await adminFetch(apiUrl(path), {
    ...init,
    credentials: "include",
    headers: { "Content-Type": "application/json", ...(init?.headers ?? {}) },
  });
  const body = await response.json().catch(() => null);
  redirectIfUnauthorized(body);
  if (!response.ok) {
    throw new Error(getServerErrorMessage(body, "请求失败，请重试"));
  }
  const data =
    body && typeof body === "object" ? (body as { data?: T }).data : undefined;
  return (data ?? body) as T;
}

const path = (
  workspaceId: string,
  agentType: ConfigurableAgentType,
): string => {
  const query = new URLSearchParams({ agentType });
  return `/system/workspaces/${encodeURIComponent(workspaceId)}/agent-settings?${query}`;
};

export function fetchAgentAdvancedSettings(
  workspaceId: string,
  agentType: ConfigurableAgentType,
): Promise<AgentAdvancedSettings> {
  return request(path(workspaceId, agentType));
}

export function updateAgentAdvancedSettings(
  workspaceId: string,
  agentType: ConfigurableAgentType,
  settings: Omit<AgentAdvancedSettings, "workspaceId" | "agentType">,
): Promise<AgentAdvancedSettings> {
  return request(path(workspaceId, agentType), {
    method: "PUT",
    body: JSON.stringify(settings),
  });
}

export interface SlsProjectItem {
  projectName: string;
  description?: string;
  region?: string;
}

export interface AgenticFsFileSystemItem {
  fileSystemId: string;
  description?: string;
  regionId?: string;
  zoneId?: string;
  storageType?: string;
  protocolType?: string;
  status?: string;
}

export interface AgenticFsAccessPointItem {
  accessPointId: string;
  accessPointName?: string;
  fileSystemId: string;
  agenticSpaceId?: string;
  domainName: string;
  vpcId?: string;
  vSwitchId?: string;
  status?: string;
  enabledRam?: boolean;
  selectable: boolean;
  unavailableReason?: string;
}

const catalogPath = "/system/settings/agent-advanced";

async function resourceList<T>(path: string): Promise<T[]> {
  const result = await request<unknown>(path);
  if (!Array.isArray(result))
    throw new Error("资源目录响应格式不正确，请刷新重试");
  return result as T[];
}

export const listAdvancedSlsProjects = (): Promise<SlsProjectItem[]> =>
  resourceList(`${catalogPath}/sls-projects`);

export const listAdvancedSlsLogstores = (project: string): Promise<string[]> =>
  resourceList(
    `${catalogPath}/sls-logstores?${new URLSearchParams({ project })}`,
  );

export const listAdvancedOssBuckets = (): Promise<string[]> =>
  resourceList(`${catalogPath}/oss-buckets`);

export const listAdvancedAgenticFsFileSystems = (): Promise<
  AgenticFsFileSystemItem[]
> => resourceList(`${catalogPath}/agenticfs-file-systems`);

export const listAdvancedAgenticFsAccessPoints = (
  fileSystemId: string,
  vpcId: string,
): Promise<AgenticFsAccessPointItem[]> =>
  resourceList(
    `${catalogPath}/agenticfs-access-points?${new URLSearchParams({ fileSystemId, vpcId })}`,
  );
