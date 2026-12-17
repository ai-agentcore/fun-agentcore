import { request } from "./permission";
import type {
  CredentialListItemResult,
  CustomAgentListItemResult,
  ExternalAgentListItemResult,
  ManagedAgentListItemResult,
  McpListItemResult,
  MemoryStoreListItemResult,
  ModelConnectionListItemResult,
  ModelListItemResult,
  ServiceEndpointListItemResult,
  SkillPageResult,
  SkillPageResultPageItems,
} from "../api/dto/agentcore";
import type { AgentCorePageResult, ApiResponse } from "../api/dto/funagent";
import type { KnowledgeBaseResult } from "../api/dto/knowledgeBase";

export type AccessMode = "ALL" | "SELECTED";
export type AccessSubjectType = "user" | "group";

export interface WorkspaceGrantView {
  workspaceId: string;
  workspaceName?: string;
  regionId?: string;
  status?: string;
  direct?: { accessMode?: AccessMode } | null;
  inherited?: Array<{
    userGroupId?: string;
    userGroupName?: string;
    accessMode?: AccessMode;
  }>;
  effective?: { accessMode?: AccessMode } | null;
}

export interface SelectedWorkspaceResources {
  managedAgentIds: string[];
  customAgentIds: string[];
  externalAgentIds: string[];
  serviceEndpointIds: string[];
  modelConnectionIds: string[];
  modelIds: string[];
  credentialIds: string[];
  mcpServerIds: string[];
  skillNames: string[];
  memoryStoreNames: string[];
  knowledgeBaseIds: string[];
}

export type SelectedResourceField = keyof SelectedWorkspaceResources;

export interface WorkspaceResourceScope {
  accessMode?: AccessMode;
  selectedResources?: Partial<SelectedWorkspaceResources>;
}

export interface WorkspaceResourceAuthorization {
  workspaceId: string;
  direct?: WorkspaceResourceScope | null;
  inherited?: Array<
    WorkspaceResourceScope & {
      userGroupId?: string;
      userGroupName?: string;
    }
  >;
  effective?: WorkspaceResourceScope | null;
}

export interface WorkspaceQuotaItem {
  resourceType: string;
  directLimit?: number | null;
  groupLimit?: number | null;
  systemDefaultLimit: number;
  limit: number;
  source: string;
  used?: number;
  remaining?: number;
}

export interface WorkspaceQuotaResult {
  userId?: string;
  userGroupId?: string;
  workspaceId: string;
  items: WorkspaceQuotaItem[];
}

export interface AgentCoreResourceCatalogItem {
  id: string;
  resourceId?: string;
  name: string;
  status?: string;
  description?: string;
}

export interface SelectedResourceDetail {
  resourceType: string;
  resourceId: string;
  resourceName: string;
}

export interface AgentCoreResourceCatalogPage {
  items: AgentCoreResourceCatalogItem[];
  nextToken?: string;
  nextPageNumber?: number;
}

export interface AgentCoreResourceTypeDefinition {
  resourceType: string;
  label: string;
  path: string;
  selectedField: SelectedResourceField;
}

export const AGENTCORE_RESOURCE_TYPES: AgentCoreResourceTypeDefinition[] = [
  {
    resourceType: "ManagedAgent",
    label: "托管 Harness",
    path: "managed-agents",
    selectedField: "managedAgentIds",
  },
  {
    resourceType: "CustomAgent",
    label: "自定义镜像",
    path: "custom-agents",
    selectedField: "customAgentIds",
  },
  {
    resourceType: "ExternalAgent",
    label: "外部 Agent",
    path: "external-agents",
    selectedField: "externalAgentIds",
  },
  {
    resourceType: "ServiceEndpoint",
    label: "调用端点",
    path: "service-endpoints",
    selectedField: "serviceEndpointIds",
  },
  {
    resourceType: "ModelConnection",
    label: "模型连接",
    path: "model-connections",
    selectedField: "modelConnectionIds",
  },
  {
    resourceType: "Model",
    label: "模型",
    path: "models",
    selectedField: "modelIds",
  },
  {
    resourceType: "Credential",
    label: "凭证",
    path: "credentials",
    selectedField: "credentialIds",
  },
  {
    resourceType: "Mcp",
    label: "工具",
    path: "mcp-servers",
    selectedField: "mcpServerIds",
  },
  {
    resourceType: "MemoryStore",
    label: "记忆",
    path: "memorystores",
    selectedField: "memoryStoreNames",
  },
  {
    resourceType: "KnowledgeBase",
    label: "知识库",
    path: "knowledge-bases",
    selectedField: "knowledgeBaseIds",
  },
  {
    resourceType: "Skill",
    label: "Skill",
    path: "skills",
    selectedField: "skillNames",
  },
];

const emptySelectedResources = (): SelectedWorkspaceResources => ({
  managedAgentIds: [],
  customAgentIds: [],
  externalAgentIds: [],
  serviceEndpointIds: [],
  modelConnectionIds: [],
  modelIds: [],
  credentialIds: [],
  mcpServerIds: [],
  skillNames: [],
  memoryStoreNames: [],
  knowledgeBaseIds: [],
});

export const normalizeSelectedResources = (
  value?: Partial<SelectedWorkspaceResources> | null,
): SelectedWorkspaceResources => {
  const empty = emptySelectedResources();
  for (const key of Object.keys(empty) as SelectedResourceField[]) {
    empty[key] = Array.isArray(value?.[key]) ? [...(value?.[key] ?? [])] : [];
  }
  return empty;
};

const subjectBase = (type: AccessSubjectType, id: string): string =>
  type === "user"
    ? `/manage/users/${encodeURIComponent(id)}`
    : `/user-groups/${encodeURIComponent(id)}`;

export async function listSubjectWorkspaceGrants(
  type: AccessSubjectType,
  id: string,
): Promise<WorkspaceGrantView[]> {
  const raw = await request<ApiResponse<WorkspaceGrantView[]>>(
    `${subjectBase(type, id)}/workspaces`,
  );
  return raw.data ?? [];
}

export async function replaceSubjectWorkspaceGrants(
  type: AccessSubjectType,
  id: string,
  workspaces: Array<{
    workspaceId: string;
    workspaceName: string;
    accessMode: AccessMode;
  }>,
): Promise<void> {
  await request(`${subjectBase(type, id)}/workspaces`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ workspaces }),
  });
}

export async function getSubjectWorkspaceResources(
  type: AccessSubjectType,
  id: string,
  workspaceId: string,
): Promise<WorkspaceResourceAuthorization> {
  const params = new URLSearchParams({ workspaceId });
  const raw = await request<ApiResponse<WorkspaceResourceAuthorization>>(
    `${subjectBase(type, id)}/resources?${params.toString()}`,
  );
  if (!raw.data) throw new Error("工作空间资源授权响应为空");
  return raw.data;
}

export async function replaceSubjectWorkspaceResources(
  type: AccessSubjectType,
  id: string,
  workspaceId: string,
  selectedResources: SelectedWorkspaceResources,
  resourceDetails: SelectedResourceDetail[],
): Promise<void> {
  await request(`${subjectBase(type, id)}/resources`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ workspaceId, selectedResources, resourceDetails }),
  });
}

export async function getSubjectWorkspaceQuota(
  type: AccessSubjectType,
  id: string,
  workspaceId: string,
): Promise<WorkspaceQuotaResult> {
  const raw = await request<ApiResponse<WorkspaceQuotaResult>>(
    `${subjectBase(type, id)}/workspaces/${encodeURIComponent(workspaceId)}/quota`,
  );
  if (!raw.data) throw new Error("工作空间配额响应为空");
  return raw.data;
}

export async function replaceSubjectWorkspaceQuota(
  type: AccessSubjectType,
  id: string,
  workspaceId: string,
  items: Array<{ resourceType: string; limit: number }>,
): Promise<WorkspaceQuotaResult> {
  const raw = await request<ApiResponse<WorkspaceQuotaResult>>(
    `${subjectBase(type, id)}/workspaces/${encodeURIComponent(workspaceId)}/quota`,
    {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ items }),
    },
  );
  if (!raw.data) throw new Error("工作空间配额响应为空");
  return raw.data;
}

type ResourceCatalogSource =
  | ManagedAgentListItemResult
  | CustomAgentListItemResult
  | ExternalAgentListItemResult
  | ServiceEndpointListItemResult
  | ModelConnectionListItemResult
  | ModelListItemResult
  | CredentialListItemResult
  | McpListItemResult
  | MemoryStoreListItemResult
  | KnowledgeBaseResult
  | SkillPageResultPageItems;

function toCatalogItem(
  resourceType: string,
  source: ResourceCatalogSource,
): AgentCoreResourceCatalogItem | null {
  if (resourceType === "ManagedAgent") {
    const item = source as ManagedAgentListItemResult;
    return item.agentId
      ? {
          id: item.agentId,
          name: item.name ?? item.agentId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "CustomAgent") {
    const item = source as CustomAgentListItemResult;
    return item.agentId
      ? {
          id: item.agentId,
          name: item.name ?? item.agentId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "ExternalAgent") {
    const item = source as ExternalAgentListItemResult;
    return item.agentId
      ? {
          id: item.agentId,
          name: item.name ?? item.agentId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "ServiceEndpoint") {
    const item = source as ServiceEndpointListItemResult;
    return item.serviceEndpointId
      ? {
          id: item.serviceEndpointId,
          name: item.name ?? item.serviceEndpointId,
          status: item.status,
        }
      : null;
  }
  if (resourceType === "ModelConnection") {
    const item = source as ModelConnectionListItemResult;
    return item.connectionId
      ? {
          id: item.connectionId,
          name: item.name ?? item.connectionId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "Model") {
    const item = source as ModelListItemResult;
    return item.modelId
      ? {
          id: item.modelId,
          name: item.modelName ?? item.modelId,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "Credential") {
    const item = source as CredentialListItemResult;
    return item.credentialId
      ? {
          id: item.credentialId,
          name: item.name ?? item.credentialId,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "Mcp") {
    const item = source as McpListItemResult;
    return item.mcpServerId
      ? {
          id: item.mcpServerId,
          name: item.name ?? item.mcpServerId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "KnowledgeBase") {
    const item = source as KnowledgeBaseResult;
    return item.knowledgeBaseId
      ? {
          id: item.knowledgeBaseId,
          name: item.name ?? item.knowledgeBaseId,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  if (resourceType === "MemoryStore") {
    const item = source as MemoryStoreListItemResult;
    return item.memoryStoreName
      ? {
          id: item.memoryStoreName,
          resourceId: item.memoryStoreId ?? item.memoryStoreName,
          name: item.memoryStoreName,
          status: item.status,
          description: item.description,
        }
      : null;
  }
  const item = source as SkillPageResultPageItems;
  return item.name
    ? { id: item.name, name: item.name, description: item.description }
    : null;
}

export async function listAgentCoreResourceCatalog(
  workspaceId: string,
  definition: AgentCoreResourceTypeDefinition,
  page?: { nextToken?: string; pageNumber?: number },
): Promise<AgentCoreResourceCatalogPage> {
  const skillRequest = definition.resourceType === "Skill";
  const params = skillRequest
    ? new URLSearchParams({
        pageNo: String(page?.pageNumber ?? 1),
        pageSize: "50",
      })
    : new URLSearchParams({ maxResults: "100" });
  if (!skillRequest && page?.nextToken) {
    params.set("nextToken", page.nextToken);
  }
  const raw = await request<
    ApiResponse<AgentCorePageResult<ResourceCatalogSource> | SkillPageResult>
  >(
    `/manage/resources/workspaces/${encodeURIComponent(workspaceId)}/${definition.path}?${params.toString()}`,
  );
  const body = raw.data;
  const skillPage =
    definition.resourceType === "Skill"
      ? (body as SkillPageResult | undefined)
      : undefined;
  const tokenPage =
    definition.resourceType !== "Skill"
      ? (body as AgentCorePageResult<ResourceCatalogSource> | undefined)
      : undefined;
  const rows = skillPage?.pageItems ?? tokenPage?.items ?? [];
  const items = rows
    .map((row) => toCatalogItem(definition.resourceType, row))
    .filter((item): item is AgentCoreResourceCatalogItem => item !== null);

  const nextToken = tokenPage?.nextToken || undefined;
  const currentPage = skillPage?.pageNumber ?? page?.pageNumber ?? 1;
  const pagesAvailable = skillPage?.pagesAvailable ?? currentPage;
  return {
    items,
    nextToken,
    nextPageNumber:
      !nextToken && currentPage < pagesAvailable ? currentPage + 1 : undefined,
  };
}
