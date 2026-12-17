import { request } from "./client";
import type {
  ServiceEndpointApiKeyResult,
  ServiceEndpointListItemResult,
} from "./dto/agentcore";
import type { AgentCorePageResult, ApiResponse } from "./dto/funagent";

export type AgentCoreServiceEndpoint = ServiceEndpointListItemResult & {
  serviceEndpointId: string;
};

function workspacePath(workspaceId: string, suffix: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}${suffix}`;
}

function hasEndpointIdentity(
  endpoint: ServiceEndpointListItemResult,
): endpoint is AgentCoreServiceEndpoint {
  return Boolean(endpoint.serviceEndpointId);
}

export async function listAgentCoreServiceEndpoints(
  workspaceId: string,
  agentId: string,
): Promise<AgentCoreServiceEndpoint[]> {
  const items: ServiceEndpointListItemResult[] = [];
  const visitedTokens = new Set<string>();
  let nextToken: string | undefined;

  do {
    const query = new URLSearchParams({
      agentId,
      maxResults: "100",
    });
    if (nextToken) query.set("nextToken", nextToken);
    const raw = await request<
      ApiResponse<AgentCorePageResult<ServiceEndpointListItemResult>>
    >(`${workspacePath(workspaceId, "/service-endpoints")}?${query}`);
    items.push(...(raw.data?.items ?? []));
    const candidate = raw.data?.nextToken || undefined;
    if (candidate && visitedTokens.has(candidate)) {
      throw new Error("Service Endpoint API 返回了重复的分页令牌");
    }
    if (candidate) visitedTokens.add(candidate);
    nextToken = candidate;
  } while (nextToken);

  return items.filter(hasEndpointIdentity);
}

export async function getAgentCoreServiceEndpointApiKey(
  workspaceId: string,
  serviceEndpointId: string,
): Promise<ServiceEndpointApiKeyResult> {
  const raw = await request<ApiResponse<ServiceEndpointApiKeyResult>>(
    workspacePath(
      workspaceId,
      `/service-endpoints/${encodeURIComponent(serviceEndpointId)}/api-key/get`,
    ),
    { method: "POST" },
  );
  if (!raw.data?.apiKey || !raw.data.apiKeyName) {
    throw new Error("Service Endpoint 鉴权信息不完整");
  }
  return raw.data;
}

export function findAgentCoreServiceEndpoint(
  endpoints: AgentCoreServiceEndpoint[],
  agentId: string,
): AgentCoreServiceEndpoint | undefined {
  const candidates = endpoints.filter(
    (endpoint) =>
      endpoint.target?.agentId === agentId &&
      endpoint.status?.toUpperCase() !== "DELETING",
  );
  const ready = (endpoint: AgentCoreServiceEndpoint) =>
    endpoint.status?.toUpperCase() === "READY";
  const defaultEndpoint = (endpoint: AgentCoreServiceEndpoint) =>
    endpoint.endpointType?.toUpperCase() === "DEFAULT";
  const latestVersion = (endpoint: AgentCoreServiceEndpoint) =>
    endpoint.target?.agentVersion?.toLowerCase() === "latest";

  return (
    candidates.find(
      (endpoint) =>
        ready(endpoint) && defaultEndpoint(endpoint) && latestVersion(endpoint),
    ) ??
    candidates.find(
      (endpoint) => ready(endpoint) && defaultEndpoint(endpoint),
    ) ??
    candidates.find(ready) ??
    candidates.find(defaultEndpoint) ??
    candidates[0]
  );
}

export function resolveAgentCoreServiceEndpointUrl(
  endpoint: AgentCoreServiceEndpoint,
): string | undefined {
  const addresses = (endpoint.accessUrls ?? []).filter((item) =>
    Boolean(item.url?.trim()),
  );
  const isReady = (status?: string) => status?.toUpperCase() === "READY";
  const isInternet = (accessType?: string) =>
    accessType?.toUpperCase() === "INTERNET";
  const selected =
    addresses.find(
      (item) => isInternet(item.accessType) && isReady(item.status),
    ) ??
    addresses.find((item) => isReady(item.status)) ??
    addresses.find((item) => isInternet(item.accessType)) ??
    addresses[0];
  return selected?.url?.trim() || undefined;
}
