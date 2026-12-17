import React, { useEffect, useMemo, useState } from "react";
import {
  Boxes,
  ChevronRight,
  Gauge,
  Globe2,
  Loader2,
  RefreshCw,
  Search,
  ShieldCheck,
  X,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { listResourceWorkspaces } from "../../services/resource";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import { buildWorkspaceGrantItems } from "../../utils/workspaceGrants";
import {
  AGENTCORE_RESOURCE_TYPES,
  type AccessMode,
  type AccessSubjectType,
  type AgentCoreResourceCatalogItem,
  type SelectedResourceDetail,
  type SelectedWorkspaceResources,
  type WorkspaceGrantView,
  type WorkspaceQuotaItem,
  type WorkspaceResourceAuthorization,
  getSubjectWorkspaceQuota,
  getSubjectWorkspaceResources,
  listAgentCoreResourceCatalog,
  listSubjectWorkspaceGrants,
  normalizeSelectedResources,
  replaceSubjectWorkspaceGrants,
  replaceSubjectWorkspaceQuota,
  replaceSubjectWorkspaceResources,
} from "../../services/agentcoreAccess";

interface WorkspaceAccessDrawerProps {
  isOpen: boolean;
  subjectType: AccessSubjectType;
  subjectId: string;
  subjectName: string;
  onClose: () => void;
  onSuccess?: () => void;
}

type DrawerTab = "workspace" | "resources" | "quota";

interface DirectWorkspaceDraft {
  enabled: boolean;
  accessMode: AccessMode;
}

const RESOURCE_LABEL = new Map(
  AGENTCORE_RESOURCE_TYPES.map((item) => [item.resourceType, item.label]),
);
const visibleQuotaItems = (items: WorkspaceQuotaItem[] = []) =>
  items.filter((item) => item.resourceType !== "ExternalAgent");

const resourceDetailKey = (resourceType: string, accessKey: string) =>
  `${resourceType}\u0000${accessKey}`;

const mergeSelectedResources = (
  values: Array<Partial<SelectedWorkspaceResources> | null | undefined>,
): SelectedWorkspaceResources => {
  const merged = normalizeSelectedResources();
  for (const field of Object.keys(merged) as Array<
    keyof SelectedWorkspaceResources
  >) {
    merged[field] = [
      ...new Set(
        values.flatMap((value) =>
          Array.isArray(value?.[field]) ? (value[field] ?? []) : [],
        ),
      ),
    ];
  }
  return merged;
};

const WorkspaceAccessDrawer: React.FC<WorkspaceAccessDrawerProps> = ({
  isOpen,
  subjectType,
  subjectId,
  subjectName,
  onClose,
  onSuccess,
}) => {
  const [activeTab, setActiveTab] = useState<DrawerTab>("workspace");
  const [workspaceSearch, setWorkspaceSearch] = useState("");
  const [catalog, setCatalog] = useState<Array<{ id: string; name: string }>>(
    [],
  );
  const [grants, setGrants] = useState<WorkspaceGrantView[]>([]);
  const [workspaceDraft, setWorkspaceDraft] = useState<
    Record<string, DirectWorkspaceDraft>
  >({});
  const [loading, setLoading] = useState(false);
  const [savingWorkspace, setSavingWorkspace] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [selectedWorkspaceId, setSelectedWorkspaceId] = useState("");
  const [resourceAuthorizationLoading, setResourceAuthorizationLoading] =
    useState(false);
  const [resourceAuthorization, setResourceAuthorization] =
    useState<WorkspaceResourceAuthorization | null>(null);
  const [selectedResources, setSelectedResources] =
    useState<SelectedWorkspaceResources>(() => normalizeSelectedResources());
  const [activeResourceType, setActiveResourceType] = useState(
    AGENTCORE_RESOURCE_TYPES[0].resourceType,
  );
  const [resourceCatalog, setResourceCatalog] = useState<
    AgentCoreResourceCatalogItem[]
  >([]);
  const [resourceDetailsByKey, setResourceDetailsByKey] = useState<
    Record<string, SelectedResourceDetail>
  >({});
  const [resourceSearch, setResourceSearch] = useState("");
  const [resourceCatalogLoading, setResourceCatalogLoading] = useState(false);
  const [resourceNextToken, setResourceNextToken] = useState<string>();
  const [resourceNextPage, setResourceNextPage] = useState<number>();
  const [savingResources, setSavingResources] = useState(false);

  const [quotaItems, setQuotaItems] = useState<WorkspaceQuotaItem[]>([]);
  const [quotaDraft, setQuotaDraft] = useState<Record<string, string>>({});
  const [quotaLoading, setQuotaLoading] = useState(false);
  const [savingQuota, setSavingQuota] = useState(false);
  const drawerScope = `${isOpen ? "open" : "closed"}:${subjectType}:${subjectId}`;
  const beginAccessRequest = useScopedRequestGuard(drawerScope);
  const beginResourceRequest = useScopedRequestGuard(
    `${drawerScope}:${selectedWorkspaceId}`,
  );
  const beginCatalogRequest = useScopedRequestGuard(
    `${drawerScope}:${selectedWorkspaceId}:${activeResourceType}`,
  );
  const beginQuotaRequest = useScopedRequestGuard(
    `${drawerScope}:${selectedWorkspaceId}`,
  );

  const loadAccess = async (force = false) => {
    if (!subjectId) return;
    const isCurrent = beginAccessRequest("access");
    setLoading(true);
    setError(null);
    try {
      const [workspaceList, workspaceGrants] = await Promise.all([
        listResourceWorkspaces({ force }),
        listSubjectWorkspaceGrants(subjectType, subjectId),
      ]);
      if (!isCurrent()) return;
      setCatalog(workspaceList);
      setGrants(workspaceGrants);
      const nextDraft: Record<string, DirectWorkspaceDraft> = {};
      for (const grant of workspaceGrants) {
        if (grant.direct?.accessMode) {
          nextDraft[grant.workspaceId] = {
            enabled: true,
            accessMode: grant.direct.accessMode,
          };
        }
      }
      setWorkspaceDraft(nextDraft);
    } catch (caught) {
      if (isCurrent()) {
        setError(caught instanceof Error ? caught.message : "加载授权失败");
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  };

  useEffect(() => {
    setLoading(false);
    setSavingWorkspace(false);
    setResourceAuthorizationLoading(false);
    setResourceCatalogLoading(false);
    setSavingResources(false);
    setQuotaLoading(false);
    setSavingQuota(false);
    setActiveTab("workspace");
    setSelectedWorkspaceId("");
    setResourceAuthorization(null);
    setSelectedResources(normalizeSelectedResources());
    setResourceCatalog([]);
    setResourceDetailsByKey({});
    setQuotaItems([]);
    setQuotaDraft({});
    if (!isOpen) return;
    void loadAccess();
  }, [isOpen, subjectId, subjectType]);

  const workspaceRows = useMemo(() => {
    const byId = new Map(
      catalog.map((workspace) => [
        workspace.id,
        {
          id: workspace.id,
          name: workspace.name,
          grant: grants.find((item) => item.workspaceId === workspace.id),
        },
      ]),
    );
    for (const grant of grants) {
      if (!byId.has(grant.workspaceId)) {
        byId.set(grant.workspaceId, {
          id: grant.workspaceId,
          name: grant.workspaceName || "未命名工作空间",
          grant,
        });
      }
    }
    const search = workspaceSearch.trim().toLowerCase();
    return [...byId.values()].filter(
      (workspace) => !search || workspace.name.toLowerCase().includes(search),
    );
  }, [catalog, grants, workspaceSearch]);

  const authorizedWorkspaces = useMemo(
    () =>
      workspaceRows.filter(
        (workspace) =>
          workspace.grant?.effective?.accessMode ||
          workspaceDraft[workspace.id]?.enabled,
      ),
    [workspaceRows, workspaceDraft],
  );

  useEffect(() => {
    if (activeTab === "workspace") return;
    if (
      selectedWorkspaceId &&
      authorizedWorkspaces.some(
        (workspace) => workspace.id === selectedWorkspaceId,
      )
    ) {
      return;
    }
    setSelectedWorkspaceId(authorizedWorkspaces[0]?.id ?? "");
  }, [activeTab, authorizedWorkspaces, selectedWorkspaceId]);

  useEffect(() => {
    setSavingResources(false);
    setSavingQuota(false);
    setResourceAuthorization(null);
    setSelectedResources(normalizeSelectedResources());
    setResourceCatalog([]);
    setResourceDetailsByKey({});
    setResourceNextToken(undefined);
    setResourceNextPage(undefined);
    setQuotaItems([]);
    setQuotaDraft({});
  }, [selectedWorkspaceId, subjectId, subjectType]);

  const saveWorkspaceAccess = async () => {
    const isCurrent = beginAccessRequest("save-workspace");
    const operationSubjectType = subjectType;
    const operationSubjectId = subjectId;
    setSavingWorkspace(true);
    setError(null);
    try {
      const workspaces = buildWorkspaceGrantItems(workspaceDraft, workspaceRows);
      await replaceSubjectWorkspaceGrants(
        operationSubjectType,
        operationSubjectId,
        workspaces,
      );
      if (isCurrent()) {
        await loadAccess(true);
        toast.success("工作空间授权已更新");
        onSuccess?.();
      }
    } catch (caught) {
      if (isCurrent()) {
        const message =
          caught instanceof Error ? caught.message : "保存授权失败";
        setError(message);
        toast.error(message);
      }
    } finally {
      if (isCurrent()) setSavingWorkspace(false);
    }
  };

  const activeDefinition =
    AGENTCORE_RESOURCE_TYPES.find(
      (item) => item.resourceType === activeResourceType,
    ) ?? AGENTCORE_RESOURCE_TYPES[0];

  const loadResourceAuthorization = async () => {
    if (!selectedWorkspaceId) return;
    const isCurrent = beginResourceRequest("authorization");
    setResourceAuthorizationLoading(true);
    setResourceAuthorization(null);
    setSelectedResources(normalizeSelectedResources());
    setError(null);
    try {
      const result = await getSubjectWorkspaceResources(
        subjectType,
        subjectId,
        selectedWorkspaceId,
      );
      if (!isCurrent()) return;
      setResourceAuthorization(result);
      setSelectedResources(
        normalizeSelectedResources(result.direct?.selectedResources),
      );
    } catch (caught) {
      if (isCurrent()) {
        setError(
          caught instanceof Error ? caught.message : "加载资源授权失败",
        );
      }
    } finally {
      if (isCurrent()) setResourceAuthorizationLoading(false);
    }
  };

  useEffect(() => {
    if (activeTab !== "resources" || !selectedWorkspaceId) return;
    void loadResourceAuthorization();
  }, [activeTab, selectedWorkspaceId, subjectId, subjectType]);

  const loadResourceCatalog = async (append = false) => {
    if (!selectedWorkspaceId) return;
    const isCurrent = beginCatalogRequest("catalog");
    setResourceCatalogLoading(true);
    setError(null);
    try {
      const page = await listAgentCoreResourceCatalog(
        selectedWorkspaceId,
        activeDefinition,
        append
          ? { nextToken: resourceNextToken, pageNumber: resourceNextPage }
          : undefined,
      );
      if (!isCurrent()) return;
      setResourceCatalog((current) =>
        append
          ? [
              ...current,
              ...page.items.filter(
                (item) => !current.some((existing) => existing.id === item.id),
              ),
            ]
          : page.items,
      );
      setResourceDetailsByKey((current) => {
        const next = { ...current };
        for (const item of page.items) {
          next[resourceDetailKey(activeDefinition.resourceType, item.id)] = {
            resourceType: activeDefinition.resourceType,
            resourceId: item.resourceId ?? item.id,
            resourceName: item.name,
          };
        }
        return next;
      });
      setResourceNextToken(page.nextToken);
      setResourceNextPage(page.nextPageNumber);
    } catch (caught) {
      if (isCurrent()) {
        setError(caught instanceof Error ? caught.message : "加载资源目录失败");
      }
    } finally {
      if (isCurrent()) setResourceCatalogLoading(false);
    }
  };

  useEffect(() => {
    if (activeTab !== "resources" || !selectedWorkspaceId) return;
    setResourceSearch("");
    setResourceCatalog([]);
    setResourceNextToken(undefined);
    setResourceNextPage(undefined);
    void loadResourceCatalog(false);
  }, [activeTab, selectedWorkspaceId, activeResourceType]);

  const directResourceMode = resourceAuthorization?.direct?.accessMode;
  const effectiveResourceMode = resourceAuthorization?.effective?.accessMode;
  const inheritedResources = mergeSelectedResources(
    (resourceAuthorization?.inherited ?? []).map(
      (scope) => scope.selectedResources,
    ),
  );
  const effectiveResources = normalizeSelectedResources(
    resourceAuthorization?.effective?.selectedResources,
  );
  const inheritedAllGroupNames = (resourceAuthorization?.inherited ?? [])
    .filter((scope) => scope.accessMode === "ALL")
    .map((scope) => scope.userGroupName)
    .filter((name): name is string => Boolean(name));
  const inheritedSelectedScopes = (
    resourceAuthorization?.inherited ?? []
  ).filter((scope) => scope.accessMode === "SELECTED");
  const inheritedSelectedGroupNames = inheritedSelectedScopes
    .map((scope) => scope.userGroupName)
    .filter((name): name is string => Boolean(name));
  const allAccessSources = [
    ...(directResourceMode === "ALL" ? ["直接授权"] : []),
    ...inheritedAllGroupNames.map((name) => `用户组“${name}”的继承授权`),
  ];
  const inheritedSelectedSource =
    inheritedSelectedGroupNames.length > 0
      ? `用户组“${inheritedSelectedGroupNames.join("、")}”`
      : "所属用户组";
  const allAccessMessage =
    subjectType === "group"
      ? "当前用户组可访问该工作空间的全部资源。ALL 模式不需要维护资源清单。"
      : `当前用户通过${allAccessSources.join("及") || "生效授权"}，可访问该工作空间的全部资源。ALL 模式不需要维护资源清单。`;
  const canEditDirectResources =
    directResourceMode === "SELECTED" && effectiveResourceMode === "SELECTED";
  const currentDirectSelectedIds =
    selectedResources[activeDefinition.selectedField];
  const currentInheritedSelectedIds =
    inheritedResources[activeDefinition.selectedField];
  const currentEffectiveSelectedIds =
    effectiveResources[activeDefinition.selectedField];
  const filteredResourceCatalog = resourceCatalog.filter((item) => {
    const search = resourceSearch.trim().toLowerCase();
    return (
      !search ||
      item.name.toLowerCase().includes(search) ||
      item.id.toLowerCase().includes(search)
    );
  });

  const toggleResource = (resourceId: string) => {
    const field = activeDefinition.selectedField;
    setSelectedResources((current) => {
      const selected = current[field];
      return {
        ...current,
        [field]: selected.includes(resourceId)
          ? selected.filter((id) => id !== resourceId)
          : [...selected, resourceId],
      };
    });
  };

  const saveResources = async () => {
    if (effectiveResourceMode === "ALL") {
      setError("当前生效权限为 ALL，不需要维护资源清单");
      return;
    }
    if (directResourceMode !== "SELECTED") {
      setError("请先把该工作空间的直接授权方式设置为 SELECTED 并保存");
      return;
    }
    const isCurrent = beginResourceRequest("save-resources");
    const operationSubjectType = subjectType;
    const operationSubjectId = subjectId;
    const operationWorkspaceId = selectedWorkspaceId;
    setSavingResources(true);
    setError(null);
    try {
      const resourceDetails = AGENTCORE_RESOURCE_TYPES.flatMap((definition) =>
        selectedResources[definition.selectedField]
          .map(
            (accessKey) =>
              resourceDetailsByKey[
                resourceDetailKey(definition.resourceType, accessKey)
              ],
          )
          .filter(
            (detail): detail is SelectedResourceDetail => detail !== undefined,
          ),
      );
      await replaceSubjectWorkspaceResources(
        operationSubjectType,
        operationSubjectId,
        operationWorkspaceId,
        selectedResources,
        resourceDetails,
      );
      if (isCurrent()) {
        toast.success("工作空间资源范围已更新");
        onSuccess?.();
      }
    } catch (caught) {
      if (isCurrent()) {
        const message =
          caught instanceof Error ? caught.message : "保存资源范围失败";
        setError(message);
        toast.error(message);
      }
    } finally {
      if (isCurrent()) setSavingResources(false);
    }
  };

  const loadQuota = async () => {
    if (!selectedWorkspaceId) return;
    const isCurrent = beginQuotaRequest("quota");
    setQuotaLoading(true);
    setError(null);
    try {
      const result = await getSubjectWorkspaceQuota(
        subjectType,
        subjectId,
        selectedWorkspaceId,
      );
      if (!isCurrent()) return;
      setQuotaItems(visibleQuotaItems(result.items));
      setQuotaDraft(
        Object.fromEntries(
          (result.items ?? []).map((item) => [
            item.resourceType,
            String(
              subjectType === "user"
                ? (item.directLimit ?? "")
                : (item.groupLimit ?? ""),
            ),
          ]),
        ),
      );
    } catch (caught) {
      if (isCurrent()) {
        setError(caught instanceof Error ? caught.message : "加载配额失败");
      }
    } finally {
      if (isCurrent()) setQuotaLoading(false);
    }
  };

  useEffect(() => {
    if (activeTab !== "quota" || !selectedWorkspaceId) return;
    void loadQuota();
  }, [activeTab, selectedWorkspaceId, subjectId, subjectType]);

  const saveQuota = async () => {
    const items = Object.entries(quotaDraft)
      .filter(([, value]) => value.trim() !== "")
      .map(([resourceType, value]) => ({
        resourceType,
        limit: Number(value),
      }));
    if (
      items.some((item) => !Number.isInteger(item.limit) || item.limit < -1)
    ) {
      setError("配额只能是 -1 或非负整数");
      return;
    }
    const isCurrent = beginQuotaRequest("save-quota");
    const operationSubjectType = subjectType;
    const operationSubjectId = subjectId;
    const operationWorkspaceId = selectedWorkspaceId;
    setSavingQuota(true);
    setError(null);
    try {
      const result = await replaceSubjectWorkspaceQuota(
        operationSubjectType,
        operationSubjectId,
        operationWorkspaceId,
        items,
      );
      if (isCurrent()) {
        setQuotaItems(visibleQuotaItems(result.items));
        toast.success("工作空间创建配额已更新");
        onSuccess?.();
      }
    } catch (caught) {
      if (isCurrent()) {
        const message =
          caught instanceof Error ? caught.message : "保存配额失败";
        setError(message);
        toast.error(message);
      }
    } finally {
      if (isCurrent()) setSavingQuota(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex justify-end bg-black/35">
      <div className="flex h-full w-full max-w-[920px] flex-col bg-white shadow-2xl">
        <header className="flex items-center justify-between border-b border-[#E8E8E8] px-6 py-4">
          <div>
            <h2 className="text-lg font-semibold text-[#151517]">
              工作空间、资源与配额
            </h2>
            <p className="mt-1 text-sm text-[#747476]">
              {subjectType === "user" ? "用户" : "用户组"}：{subjectName}
            </p>
          </div>
          <button
            type="button"
            className="rounded-lg p-2 text-[#747476] hover:bg-[#F5F5F5]"
            onClick={onClose}
            aria-label="关闭"
          >
            <X className="h-5 w-5" />
          </button>
        </header>

        <div className="flex border-b border-[#E8E8E8] px-6">
          {(
            [
              ["workspace", "工作空间授权", Globe2],
              ["resources", "资源范围", Boxes],
              ["quota", "创建配额", Gauge],
            ] as const
          ).map(([value, label, Icon]) => (
            <button
              key={value}
              type="button"
              onClick={() => setActiveTab(value)}
              className={`flex items-center gap-2 border-b-2 px-4 py-3 text-sm font-medium ${
                activeTab === value
                  ? "border-[#3265FF] text-[#3265FF]"
                  : "border-transparent text-[#747476]"
              }`}
            >
              <Icon className="h-4 w-4" />
              {label}
            </button>
          ))}
        </div>

        {error && (
          <div className="mx-6 mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {error}
          </div>
        )}

        <main className="min-h-0 flex-1 overflow-y-auto p-6">
          {activeTab === "workspace" && (
            <div className="space-y-4">
              <div className="flex items-center gap-3">
                <div className="relative flex-1">
                  <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#BFBFBF]" />
                  <Input
                    value={workspaceSearch}
                    onChange={(event) => setWorkspaceSearch(event.target.value)}
                    placeholder="搜索工作空间名称"
                    className="pl-9"
                  />
                </div>
                <Button
                  variant="outline"
                  onClick={() => void loadAccess(true)}
                  disabled={loading}
                >
                  <RefreshCw
                    className={`mr-2 h-4 w-4 ${loading ? "animate-spin" : ""}`}
                  />
                  刷新
                </Button>
              </div>

              <div className="rounded-lg border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-800">
                工作空间是所有操作的权限边界。用户可以继承用户组授权，也可以拥有直接授权；资源范围和配额均按工作空间配置。
              </div>

              {loading ? (
                <div className="flex justify-center py-16 text-[#747476]">
                  <Loader2 className="mr-2 h-5 w-5 animate-spin" />
                  加载中
                </div>
              ) : (
                <div className="divide-y divide-[#F0F0F0] rounded-lg border border-[#E8E8E8]">
                  {workspaceRows.map((workspace) => {
                    const direct = workspaceDraft[workspace.id] ?? {
                      enabled: false,
                      accessMode: "ALL" as AccessMode,
                    };
                    const inherited = workspace.grant?.inherited ?? [];
                    return (
                      <div
                        key={workspace.id}
                        className="flex items-center gap-4 p-4"
                      >
                        <input
                          type="checkbox"
                          checked={direct.enabled}
                          onChange={(event) =>
                            setWorkspaceDraft((current) => ({
                              ...current,
                              [workspace.id]: {
                                ...direct,
                                enabled: event.target.checked,
                              },
                            }))
                          }
                          className="h-4 w-4 rounded border-[#D9D9D9]"
                        />
                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="font-medium text-[#151517]">
                              {workspace.name}
                            </span>
                            {inherited.map((item) => (
                              <span
                                key={`${item.userGroupId}-${item.accessMode}`}
                                className="rounded bg-violet-50 px-2 py-0.5 text-xs text-violet-700"
                              >
                                继承 {item.userGroupName || "用户组"} ·{" "}
                                {item.accessMode}
                              </span>
                            ))}
                          </div>
                        </div>
                        <select
                          value={direct.accessMode}
                          disabled={!direct.enabled}
                          onChange={(event) =>
                            setWorkspaceDraft((current) => ({
                              ...current,
                              [workspace.id]: {
                                enabled: true,
                                accessMode: event.target.value as AccessMode,
                              },
                            }))
                          }
                          className="rounded-lg border border-[#D9D9D9] bg-white px-3 py-2 text-sm disabled:bg-[#F5F5F5]"
                        >
                          <option value="ALL">ALL · 工作空间全部资源</option>
                          <option value="SELECTED">SELECTED · 指定资源</option>
                        </select>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {activeTab !== "workspace" && (
            <div className="mb-5 flex items-center gap-3 rounded-lg border border-[#E8E8E8] bg-[#FAFAFA] p-3">
              <Globe2 className="h-4 w-4 text-[#3265FF]" />
              <span className="text-sm font-medium text-[#333333]">
                工作空间
              </span>
              <select
                value={selectedWorkspaceId}
                onChange={(event) => setSelectedWorkspaceId(event.target.value)}
                className="min-w-0 flex-1 rounded-lg border border-[#D9D9D9] bg-white px-3 py-2 text-sm"
              >
                {authorizedWorkspaces.map((workspace) => (
                  <option key={workspace.id} value={workspace.id}>
                    {workspace.name}
                  </option>
                ))}
              </select>
            </div>
          )}

          {activeTab !== "workspace" && authorizedWorkspaces.length === 0 && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-8 text-center text-sm text-amber-800">
              请先在“工作空间授权”中授权并保存工作空间。
            </div>
          )}

          {activeTab === "resources" && authorizedWorkspaces.length > 0 && (
            <div className="space-y-4">
              {resourceAuthorizationLoading && (
                <div className="flex items-center text-sm text-[#747476]">
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                  正在读取已有资源授权
                </div>
              )}
              {!resourceAuthorizationLoading &&
                effectiveResourceMode === "ALL" && (
                  <div className="rounded-lg border border-[#D9E5FF] bg-[#F4F7FF] px-4 py-3 text-sm text-[#1A3F9E]">
                    {allAccessMessage}
                  </div>
                )}
              {!resourceAuthorizationLoading &&
                effectiveResourceMode === "SELECTED" &&
                directResourceMode !== "SELECTED" && (
                  <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
                    当前资源范围继承自{inheritedSelectedSource}
                    。继承资源只读；如需为当前用户追加资源，请先在“工作空间授权”中增加
                    SELECTED 直接授权并保存。
                  </div>
                )}
              {!resourceAuthorizationLoading &&
                effectiveResourceMode === "SELECTED" &&
                directResourceMode === "SELECTED" &&
                inheritedSelectedScopes.length > 0 && (
                  <div className="rounded-lg border border-[#D9E5FF] bg-[#F4F7FF] px-4 py-3 text-sm text-[#1A3F9E]">
                    最终资源范围由直接授权与{inheritedSelectedSource}
                    的继承授权合并；继承资源不能在此取消。
                  </div>
                )}
              {!resourceAuthorizationLoading && !effectiveResourceMode && (
                <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
                  当前没有生效的工作空间授权，请先完成工作空间授权并保存。
                </div>
              )}
              {!resourceAuthorizationLoading &&
                effectiveResourceMode === "SELECTED" && (
                  <div className="grid grid-cols-[210px_minmax(0,1fr)] gap-4">
                    <div className="rounded-lg border border-[#E8E8E8] p-2">
                      {AGENTCORE_RESOURCE_TYPES.map((definition) => (
                        <button
                          key={definition.resourceType}
                          type="button"
                          onClick={() =>
                            setActiveResourceType(definition.resourceType)
                          }
                          className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-sm ${
                            activeResourceType === definition.resourceType
                              ? "bg-blue-50 font-medium text-[#3265FF]"
                              : "text-[#333333] hover:bg-[#F5F5F5]"
                          }`}
                        >
                          <span>{definition.label}</span>
                          <span className="text-xs tabular-nums">
                            {
                              effectiveResources[definition.selectedField]
                                .length
                            }
                          </span>
                        </button>
                      ))}
                    </div>
                    <div className="min-w-0 rounded-lg border border-[#E8E8E8]">
                      <div className="flex items-center gap-3 border-b border-[#E8E8E8] p-3">
                        <div className="relative flex-1">
                          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#BFBFBF]" />
                          <Input
                            value={resourceSearch}
                            onChange={(event) =>
                              setResourceSearch(event.target.value)
                            }
                            placeholder={`搜索${activeDefinition.label}`}
                            className="pl-9"
                          />
                        </div>
                        <span className="text-xs text-[#8C8C8C]">
                          生效 {currentEffectiveSelectedIds.length}
                          {subjectType === "user" &&
                            currentInheritedSelectedIds.length > 0 &&
                            `（继承 ${currentInheritedSelectedIds.length}）`}
                        </span>
                      </div>
                      {resourceCatalogLoading &&
                      resourceCatalog.length === 0 ? (
                        <div className="flex justify-center py-16 text-sm text-[#747476]">
                          <Loader2 className="mr-2 h-5 w-5 animate-spin" />
                          加载中
                        </div>
                      ) : (
                        <div className="max-h-[420px] divide-y divide-[#F0F0F0] overflow-y-auto">
                          {filteredResourceCatalog.map((item) => {
                            const directlySelected =
                              currentDirectSelectedIds.includes(item.id);
                            const inheritedSelected =
                              currentInheritedSelectedIds.includes(item.id);
                            const inheritedSourceNames = (
                              resourceAuthorization?.inherited ?? []
                            )
                              .filter(
                                (scope) =>
                                  scope.accessMode === "SELECTED" &&
                                  normalizeSelectedResources(
                                    scope.selectedResources,
                                  )[activeDefinition.selectedField].includes(
                                    item.id,
                                  ),
                              )
                              .map((scope) => scope.userGroupName)
                              .filter((name): name is string => Boolean(name));
                            const resourceReadOnly =
                              !canEditDirectResources || inheritedSelected;
                            return (
                              <label
                                key={item.id}
                                className={`flex items-start gap-3 px-4 py-3 hover:bg-[#FAFAFA] ${
                                  resourceReadOnly
                                    ? "cursor-not-allowed"
                                    : "cursor-pointer"
                                }`}
                              >
                                <input
                                  type="checkbox"
                                  checked={
                                    directlySelected || inheritedSelected
                                  }
                                  disabled={resourceReadOnly}
                                  onChange={() => toggleResource(item.id)}
                                  className="mt-1 h-4 w-4 rounded border-[#D9D9D9]"
                                />
                                <div className="min-w-0 flex-1">
                                  <div className="flex flex-wrap items-center gap-2">
                                    <span className="truncate text-sm font-medium text-[#151517]">
                                      {item.name}
                                    </span>
                                    {directlySelected && (
                                      <span className="rounded bg-blue-50 px-1.5 py-0.5 text-xs text-blue-700">
                                        直接授权
                                      </span>
                                    )}
                                    {inheritedSelected && (
                                      <span className="rounded bg-violet-50 px-1.5 py-0.5 text-xs text-violet-700">
                                        继承自
                                        {inheritedSourceNames.join("、") ||
                                          "用户组"}
                                      </span>
                                    )}
                                    {item.status && (
                                      <span className="rounded bg-[#F5F5F5] px-1.5 py-0.5 text-xs text-[#747476]">
                                        {item.status}
                                      </span>
                                    )}
                                  </div>
                                  <p className="mt-1 break-all text-xs text-[#8C8C8C]">
                                    {item.id}
                                  </p>
                                </div>
                              </label>
                            );
                          })}
                          {!resourceCatalogLoading &&
                            filteredResourceCatalog.length === 0 && (
                              <div className="py-16 text-center text-sm text-[#8C8C8C]">
                                没有可选资源
                              </div>
                            )}
                        </div>
                      )}
                      {(resourceNextToken || resourceNextPage) && (
                        <div className="border-t border-[#E8E8E8] p-3 text-center">
                          <Button
                            variant="outline"
                            size="sm"
                            disabled={resourceCatalogLoading}
                            onClick={() => void loadResourceCatalog(true)}
                          >
                            {resourceCatalogLoading && (
                              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                            )}
                            加载更多
                          </Button>
                        </div>
                      )}
                    </div>
                  </div>
                )}
            </div>
          )}

          {activeTab === "quota" && authorizedWorkspaces.length > 0 && (
            <div className="space-y-4">
              <div className="rounded-lg border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-800">
                配额限制用户在当前工作空间
                中创建的资源数；管理员分配给用户的资源不计入创建配额。留空表示继承下一层配置，-1
                表示不限。
              </div>
              {quotaLoading ? (
                <div className="flex justify-center py-16 text-[#747476]">
                  <Loader2 className="mr-2 h-5 w-5 animate-spin" />
                  加载中
                </div>
              ) : (
                <div className="overflow-hidden rounded-lg border border-[#E8E8E8]">
                  <table className="w-full text-left text-sm">
                    <thead className="bg-[#FAFAFA] text-[#747476]">
                      <tr>
                        <th className="px-4 py-3 font-medium">资源类型</th>
                        <th className="px-4 py-3 font-medium">本层配置</th>
                        <th className="px-4 py-3 font-medium">生效值</th>
                        <th className="px-4 py-3 font-medium">来源</th>
                        {subjectType === "user" && (
                          <th className="px-4 py-3 font-medium">
                            已创建 / 剩余
                          </th>
                        )}
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#F0F0F0]">
                      {quotaItems.map((item) => (
                        <tr key={item.resourceType}>
                          <td className="px-4 py-3 font-medium text-[#151517]">
                            {RESOURCE_LABEL.get(item.resourceType) ??
                              item.resourceType}
                          </td>
                          <td className="px-4 py-3">
                            <Input
                              type="number"
                              min={-1}
                              step={1}
                              value={quotaDraft[item.resourceType] ?? ""}
                              onChange={(event) =>
                                setQuotaDraft((current) => ({
                                  ...current,
                                  [item.resourceType]: event.target.value,
                                }))
                              }
                              placeholder="继承"
                              className="w-28"
                            />
                          </td>
                          <td className="px-4 py-3 tabular-nums text-[#333333]">
                            {item.limit === -1 ? "不限" : item.limit}
                          </td>
                          <td className="px-4 py-3 text-[#747476]">
                            {item.source}
                          </td>
                          {subjectType === "user" && (
                            <td className="px-4 py-3 tabular-nums text-[#747476]">
                              {item.used ?? 0} /{" "}
                              {item.remaining === -1
                                ? "不限"
                                : (item.remaining ?? 0)}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </main>

        <footer className="flex items-center justify-between border-t border-[#E8E8E8] px-6 py-4">
          <div className="flex items-center gap-2 text-xs text-[#8C8C8C]">
            <ShieldCheck className="h-4 w-4" />
            先授权工作空间，再配置资源范围和创建配额
          </div>
          <div className="flex items-center gap-2">
            <Button variant="outline" onClick={onClose}>
              关闭
            </Button>
            {activeTab === "workspace" && (
              <Button
                onClick={() => void saveWorkspaceAccess()}
                disabled={savingWorkspace || loading}
              >
                {savingWorkspace && (
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                )}
                保存工作空间授权
              </Button>
            )}
            {activeTab === "resources" && authorizedWorkspaces.length > 0 && (
              <Button
                onClick={() => void saveResources()}
                disabled={
                  savingResources ||
                  resourceAuthorizationLoading ||
                  !canEditDirectResources
                }
              >
                {savingResources && (
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                )}
                保存资源范围
              </Button>
            )}
            {activeTab === "quota" && authorizedWorkspaces.length > 0 && (
              <Button
                onClick={() => void saveQuota()}
                disabled={savingQuota || quotaLoading}
              >
                {savingQuota && (
                  <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                )}
                保存创建配额
              </Button>
            )}
          </div>
        </footer>
      </div>
    </div>
  );
};

export default WorkspaceAccessDrawer;
