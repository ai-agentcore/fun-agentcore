import {
  PromptVariablesEditor,
  type PromptVariableDraft,
} from "./PromptVariablesEditor";
import React, { useCallback, useEffect, useState } from "react";
import { MessageCircle, Pencil, RefreshCw, X } from "lucide-react";
import {
  getAgentCoreAgent,
  updateCustomAgent,
  updateManagedAgent,
  type AgentCoreAgentDetail,
  type AgentCoreAgentSummary,
  type AgentCoreAgentType,
  type AgentCoreNetworkInput,
} from "../api/agentCoreAgents";
import {
  listAgentCoreModels,
  type AgentCoreModel,
} from "../api/agentCoreModels";
import {
  getAgentCoreSkill,
  listAgentCoreMcpServers,
  listAgentCoreSkills,
  type AgentCoreMcpServer,
  type AgentCoreSkillSummary,
} from "../api/agentCoreTools";
import { buildAgentSkillReferences } from "../utils/agentSkillReferences";
import { AgentMcpBindings } from "./AgentMcpBindings";
import { AgentNetworkAccessFields } from "./AgentNetworkAccessFields";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { useWorkspaceDetail } from "../hooks/useWorkspaceDetail";
import {
  agentNetworkForWorkspace,
  workspaceVpcAccess,
} from "../utils/agentNetworkAccess";
import { Button } from "./ui/button";
import { Input } from "./ui/input";
import { EnvironmentVariablesEditor } from "./EnvironmentVariablesEditor";
import { AgentComputeClassSelect } from "./AgentComputeClassSelect";
import {
  customAgentRuntimeWithComputeClass,
  formatAgentComputeClass,
} from "../utils/agentComputeClass";
import {
  agentEnvironmentVariables,
  environmentVariablesError,
  type EnvironmentVariableDraft,
} from "../utils/agentEnvironment";

interface AgentCoreAgentDetailDrawerProps {
  isOpen: boolean;
  workspaceId: string;
  agent: AgentCoreAgentSummary | null;
  canEdit: boolean;
  onClose: () => void;
  onUpdated?: () => void | Promise<void>;
  onChat?: () => void;
}

const TYPE_LABEL: Record<AgentCoreAgentType, string> = {
  ManagedAgent: "托管 Harness",
  CustomAgent: "自定义镜像",
  ExternalAgent: "External Agent",
};

type ManagedAgentDetail = Extract<
  AgentCoreAgentDetail,
  { type: "ManagedAgent" }
>;

function configuredSkillRefs(detail: ManagedAgentDetail) {
  if (detail.configuredSkills) {
    return detail.configuredSkills.map((skill) => ({
      name: skill.name,
      sourceType: skill.sourceType,
      version: skill.version,
      versionSelector: skill.versionSelector,
    }));
  }
  return (detail.skills ?? [])
    .filter((skill) => !skill.fromTemplate)
    .map((skill) => ({
      name: skill.name,
      sourceType: skill.sourceType,
      version: skill.version,
      versionSelector: skill.versionSelector,
    }));
}

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

function newClientToken(): string | undefined {
  return typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : undefined;
}

const DetailField: React.FC<{
  label: string;
  value?: React.ReactNode;
  mono?: boolean;
}> = ({ label, value, mono = false }) => (
  <div className="min-w-0">
    <dt className="text-xs text-gray-500">{label}</dt>
    <dd
      className={`mt-1 break-words text-sm text-gray-900 ${mono ? "font-mono" : ""}`}
    >
      {value == null || value === "" ? "—" : value}
    </dd>
  </div>
);

const NameList: React.FC<{ values: string[]; emptyText: string }> = ({
  values,
  emptyText,
}) =>
  values.length > 0 ? (
    <div className="flex flex-wrap gap-2">
      {values.map((value, index) => (
        <span
          key={`${value}:${index}`}
          className="rounded-md bg-gray-100 px-2 py-1 text-xs text-gray-700"
        >
          {value}
        </span>
      ))}
    </div>
  ) : (
    <p className="text-sm text-gray-500">{emptyText}</p>
  );

export const AgentCoreAgentDetailDrawer: React.FC<
  AgentCoreAgentDetailDrawerProps
> = ({ isOpen, workspaceId, agent, canEdit, onClose, onUpdated, onChat }) => {
  const { showError, showSuccess } = useAlert();
  const [detail, setDetail] = useState<AgentCoreAgentDetail | null>(null);
  const usesModelConnection =
    detail?.type === "ManagedAgent" &&
    (!detail.harness?.type || detail.harness.type === "qwenpaw");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [editing, setEditing] = useState(false);
  const {
    workspace: workspaceDetail,
    loading: workspaceNetworkLoading,
    error: workspaceNetworkError,
    reload: reloadWorkspaceDetail,
  } = useWorkspaceDetail(workspaceId, isOpen && editing && canEdit);
  const vpcAccess = workspaceVpcAccess(
    workspaceDetail,
    workspaceNetworkLoading,
  );
  const [saving, setSaving] = useState(false);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [instruction, setInstruction] = useState("");
  const [environmentVariables, setEnvironmentVariables] = useState<
    EnvironmentVariableDraft[]
  >([]);
  const [environmentEdited, setEnvironmentEdited] = useState(false);
  const [customComputeClass, setCustomComputeClass] = useState("");
  const [network, setNetwork] = useState<AgentCoreNetworkInput>({});
  const [networkEdited, setNetworkEdited] = useState(false);
  const effectiveNetwork = agentNetworkForWorkspace(network, vpcAccess.enabled);
  useEffect(() => {
    if (workspaceDetail && !workspaceNetworkLoading && !vpcAccess.enabled) {
      setNetwork((current) =>
        current.accessVpc?.enabled
          ? agentNetworkForWorkspace(current, false)
          : current,
      );
    }
  }, [vpcAccess.enabled, workspaceNetworkLoading, workspaceDetail]);
  const [promptVariables, setPromptVariables] = useState<PromptVariableDraft[]>(
    [],
  );
  const [models, setModels] = useState<AgentCoreModel[]>([]);
  const [selectedModelId, setSelectedModelId] = useState("");
  const [toolServers, setToolServers] = useState<AgentCoreMcpServer[]>([]);
  const [skillOptions, setSkillOptions] = useState<string[]>([]);
  const [skillCatalog, setSkillCatalog] = useState<AgentCoreSkillSummary[]>([]);
  const [selectedToolNames, setSelectedToolNames] = useState<string[]>([]);
  const [selectedSkillNames, setSelectedSkillNames] = useState<string[]>([]);
  const [editOptionsLoading, setEditOptionsLoading] = useState(false);
  const [editOptionsReady, setEditOptionsReady] = useState(false);
  const [editOptionsError, setEditOptionsError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(
    `${isOpen}:${workspaceId}:${agent?.type ?? ""}:${agent?.agentId ?? ""}`,
  );

  const loadDetail = useCallback(async () => {
    if (!agent) return;
    const isCurrent = beginRequest("detail");
    setError(null);
    setLoading(true);
    try {
      const result = await getAgentCoreAgent(
        workspaceId,
        agent.type,
        agent.agentId,
      );
      if (isCurrent()) setDetail(result);
    } catch (reason) {
      if (isCurrent()) {
        setError(
          reason instanceof Error ? reason.message : "加载 Agent 详情失败",
        );
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [agent, beginRequest, workspaceId]);

  useEffect(() => {
    if (!isOpen || !agent) return;
    setDetail(null);
    setEditing(false);
    setSaving(false);
    setEditOptionsLoading(false);
    setEditOptionsReady(false);
    setModels([]);
    setToolServers([]);
    setSkillOptions([]);
    setSkillCatalog([]);
    void loadDetail();
  }, [agent, isOpen, loadDetail]);

  const beginEdit = async () => {
    if (!canEdit || !detail || detail.type === "ExternalAgent") return;
    setNetwork({
      accessInternet: {
        enabled: detail.network?.accessInternet?.enabled ?? true,
      },
      accessVpc: { enabled: detail.network?.accessVpc?.enabled ?? false },
    });
    setNetworkEdited(false);
    setEnvironmentVariables(
      detail.type === "CustomAgent"
        ? (detail.environment?.variables ?? []).map((item, index) => ({
            id: String(index),
            name: item.name ?? "",
            value: item.value ?? "",
          }))
        : [],
    );
    setEnvironmentEdited(false);
    setCustomComputeClass(
      detail.type === "CustomAgent"
        ? (detail.runtime?.compute?.computeClass ?? "")
        : "",
    );
    const isCurrent = beginRequest("edit-options");
    setName(detail.name ?? "");
    setDescription(detail.description ?? "");
    setInstruction(
      detail.type === "ManagedAgent" ? (detail.instruction ?? "") : "",
    );
    setPromptVariables(
      detail.type === "ManagedAgent"
        ? (detail.promptVariables ?? []).map((variable, index) => ({
            id: String(index),
            name: variable.name ?? "",
            description: variable.description ?? "",
            defaultValue: variable.defaultValue ?? "",
          }))
        : [],
    );
    setEditing(true);
    setEditOptionsError(null);
    setEditOptionsReady(false);
    setSkillCatalog([]);
    if (detail.type !== "ManagedAgent") return;

    const currentTools = (detail.tools ?? [])
      .map((item) => item.name)
      .filter((value): value is string => Boolean(value));
    const currentSkills = configuredSkillRefs(detail)
      .map((item) => item.name)
      .filter((value): value is string => Boolean(value));
    setSelectedToolNames(currentTools);
    setSelectedSkillNames(currentSkills);
    setEditOptionsLoading(true);
    try {
      const [modelItems, servers, skillItems] = await Promise.all([
        usesModelConnection
          ? listAgentCoreModels(workspaceId)
          : Promise.resolve([]),
        listAgentCoreMcpServers(workspaceId),
        listAgentCoreSkills(workspaceId),
      ]);
      if (!isCurrent()) return;
      setModels(modelItems);
      setSelectedModelId(
        modelItems.find(
          (model) =>
            model.connectionId === detail.model?.modelConnectionId &&
            model.modelName === detail.model?.modelName,
        )?.modelId ?? "",
      );
      setToolServers(servers);
      setSkillCatalog(skillItems);
      setSkillOptions([
        ...new Set([
          ...currentSkills,
          ...skillItems
            .map((item) => item.name)
            .filter((value): value is string => Boolean(value)),
        ]),
      ]);
      setEditOptionsReady(true);
    } catch (reason) {
      if (isCurrent()) {
        setEditOptionsError(
          reason instanceof Error
            ? reason.message
            : "加载模型、工具和 Skill 失败",
        );
      }
    } finally {
      if (isCurrent()) setEditOptionsLoading(false);
    }
  };

  const save = async () => {
    if (!canEdit || !detail || detail.type === "ExternalAgent") return;
    if (!detail.agentId) {
      showError({ message: "Agent 详情缺少资源 ID，无法保存" });
      return;
    }
    if (!name.trim()) {
      showError({ message: "Agent 名称不能为空" });
      return;
    }
    if (networkEdited && (workspaceNetworkLoading || !workspaceDetail)) {
      showError({ message: "请先成功读取工作空间网络配置，再保存网络修改" });
      return;
    }
    if (
      networkEdited &&
      !effectiveNetwork.accessInternet?.enabled &&
      !effectiveNetwork.accessVpc?.enabled
    ) {
      showError({ message: "公网访问和 VPC 访问至少开启一项" });
      return;
    }
    if (detail.type === "ManagedAgent") {
      const names = promptVariables.map((variable) => variable.name.trim());
      if (
        names.some((value) => !/^[A-Za-z_][A-Za-z0-9_]*$/.test(value)) ||
        new Set(names).size !== names.length
      ) {
        showError({
          message:
            "提示词变量名须以字母或下划线开头，仅含字母、数字、下划线，且不能重复",
        });
        return;
      }
    }
    if (detail.type === "CustomAgent" && environmentEdited) {
      const environmentError = environmentVariablesError(environmentVariables);
      if (environmentError) {
        showError({ message: environmentError });
        return;
      }
    }
    const isCurrent = beginRequest("save");
    setSaving(true);
    try {
      if (detail.type === "ManagedAgent") {
        const selectedModel = models.find(
          (model) => model.modelId === selectedModelId,
        );
        const currentSkills = configuredSkillRefs(detail);
        const skillReferences = editOptionsReady
          ? await buildAgentSkillReferences(
              selectedSkillNames,
              skillCatalog,
              (skillName) => getAgentCoreSkill(workspaceId, skillName),
              currentSkills,
            )
          : undefined;
        if (!isCurrent()) return;
        await updateManagedAgent(
          workspaceId,
          detail.agentId,
          {
            name: name.trim(),
            description: description.trim(),
            instruction: instruction.trim(),
            ...(networkEdited ? { network: effectiveNetwork } : {}),
            promptVariables: promptVariables.map(
              ({ name, description, defaultValue }) => ({
                name: name.trim(),
                description,
                defaultValue,
              }),
            ),
            ...(editOptionsReady
              ? {
                  // Connector Harness 使用独立模型目录，保留已有模型与账号配置。
                  ...(usesModelConnection && selectedModel
                    ? {
                        model: {
                          modelConnectionId: selectedModel.connectionId,
                          modelName: selectedModel.modelName,
                        },
                      }
                    : {}),
                  tools: [...new Set(selectedToolNames)].map((toolName) => ({
                    name: toolName,
                    type: "MCP",
                  })),
                  skills: skillReferences,
                }
              : {}),
          },
          newClientToken(),
        );
      } else {
        await updateCustomAgent(
          workspaceId,
          detail.agentId,
          {
            name: name.trim(),
            description: description.trim(),
            ...(networkEdited ? { network: effectiveNetwork } : {}),
            ...(customComputeClass !==
            (detail.runtime?.compute?.computeClass ?? "")
              ? {
                  runtime: customAgentRuntimeWithComputeClass(
                    detail.runtime,
                    customComputeClass,
                  ),
                }
              : {}),
            ...(environmentEdited
              ? {
                  environment: {
                    ...detail.environment,
                    variables: agentEnvironmentVariables(environmentVariables),
                  },
                }
              : {}),
          },
          newClientToken(),
        );
      }
      if (isCurrent()) {
        setEditing(false);
        showSuccess("Agent 更新成功");
        await loadDetail();
        await onUpdated?.();
      }
    } catch (reason) {
      if (isCurrent()) {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      }
    } finally {
      if (isCurrent()) setSaving(false);
    }
  };

  if (!isOpen || !agent) return null;
  const shown = detail ?? agent;
  const managed = detail?.type === "ManagedAgent" ? detail : null;
  const custom = detail?.type === "CustomAgent" ? detail : null;
  const toolNames =
    managed?.tools
      ?.map((item) => item.name)
      .filter((value): value is string => Boolean(value)) ?? [];
  const skillNames = (managed ? configuredSkillRefs(managed) : [])
    .map((item) => {
      if (!item.name) return null;
      const version = item.version ?? item.versionSelector?.value;
      return version ? `${item.name} · ${version}` : item.name;
    })
    .filter((value): value is string => Boolean(value));

  return (
    <>
      <button
        type="button"
        aria-label="关闭详情"
        className="fixed inset-0 z-40 bg-black/20"
        onClick={onClose}
      />
      <aside className="fixed bottom-0 right-0 top-0 z-50 flex w-full max-w-2xl flex-col border-l border-gray-200 bg-white shadow-2xl">
        <div className="flex items-start justify-between border-b px-6 py-5">
          <div className="min-w-0">
            <h2 className="truncate text-xl font-semibold text-gray-900">
              {shown.name}
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              {TYPE_LABEL[agent.type]} · {shown.status || "—"}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-2 text-gray-400 hover:bg-gray-100 hover:text-gray-700"
            aria-label="关闭"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="min-h-0 flex-1 overflow-y-auto p-6">
          {loading ? (
            <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
              <RefreshCw className="h-4 w-4 animate-spin" />
              正在加载 Agent 详情...
            </div>
          ) : error ? (
            <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <p>{error}</p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-3"
                onClick={() => void loadDetail()}
              >
                重试
              </Button>
            </div>
          ) : (
            <div className="space-y-6">
              <section>
                <h3 className="mb-3 text-sm font-semibold text-gray-900">
                  基本信息
                </h3>
                <dl className="grid grid-cols-1 gap-4 rounded-xl border border-gray-100 bg-gray-50/60 p-4 sm:grid-cols-2">
                  <DetailField label="Agent ID" value={shown.agentId} mono />
                  <DetailField label="状态" value={shown.status} />
                  <DetailField
                    label="创建时间"
                    value={formatDate(shown.createdAt)}
                  />
                  <DetailField
                    label="更新时间"
                    value={formatDate(shown.updatedAt)}
                  />
                </dl>
              </section>

              <section>
                <h3 className="mb-2 text-sm font-semibold text-gray-900">
                  描述
                </h3>
                <p className="whitespace-pre-wrap text-sm leading-6 text-gray-700">
                  {shown.description?.trim() || "暂无描述"}
                </p>
              </section>

              {managed && (
                <>
                  <section>
                    <h3 className="mb-3 text-sm font-semibold text-gray-900">
                      Agent 配置
                    </h3>
                    <dl className="grid grid-cols-1 gap-4 rounded-xl border border-gray-100 p-4 sm:grid-cols-2">
                      <DetailField
                        label="Harness"
                        value={managed.harness?.type}
                      />
                      <DetailField
                        label="模型"
                        value={managed.model?.modelName}
                      />
                      <DetailField
                        label="模型连接"
                        value={managed.model?.modelConnectionId}
                        mono
                      />
                      <DetailField
                        label="创建方式"
                        value={managed.createMode}
                      />
                    </dl>
                  </section>
                  <section>
                    <h3 className="mb-2 text-sm font-semibold text-gray-900">
                      系统指令
                    </h3>
                    <p className="whitespace-pre-wrap rounded-xl border border-gray-100 bg-gray-50/60 p-4 text-sm leading-6 text-gray-700">
                      {managed.instruction?.trim() || "暂无系统指令"}
                    </p>
                  </section>
                  <section>
                    <h3 className="mb-2 text-sm font-semibold text-gray-900">
                      工具
                    </h3>
                    <NameList values={toolNames} emptyText="暂未配置工具" />
                  </section>
                  <section>
                    <h3 className="mb-2 text-sm font-semibold text-gray-900">
                      Skill
                    </h3>
                    <NameList values={skillNames} emptyText="暂未配置 Skill" />
                  </section>
                </>
              )}

              {(managed || custom) && (
                <section>
                  <h3 className="mb-3 text-sm font-semibold text-gray-900">
                    网络访问
                  </h3>
                  <dl className="grid grid-cols-1 gap-4 rounded-xl border border-gray-100 p-4 sm:grid-cols-2">
                    <DetailField
                      label="允许访问公网"
                      value={
                        (managed ?? custom)?.network?.accessInternet?.enabled ==
                        null
                          ? "—"
                          : (managed ?? custom)?.network?.accessInternet
                                ?.enabled
                            ? "已开启"
                            : "已关闭"
                      }
                    />
                    <DetailField
                      label="允许访问工作空间 VPC"
                      value={
                        (managed ?? custom)?.network?.accessVpc?.enabled == null
                          ? "—"
                          : (managed ?? custom)?.network?.accessVpc?.enabled
                            ? "已开启"
                            : "已关闭"
                      }
                    />
                  </dl>
                </section>
              )}

              {custom && (
                <section>
                  <h3 className="mb-3 text-sm font-semibold text-gray-900">
                    资源规格
                  </h3>
                  <p className="text-sm text-gray-700">
                    {formatAgentComputeClass(
                      custom.runtime?.compute?.computeClass,
                    )}
                  </p>
                </section>
              )}

              {custom && (
                <section>
                  <h3 className="mb-3 text-sm font-semibold text-gray-900">
                    环境变量
                  </h3>
                  {custom.environment?.variables?.length ? (
                    <dl className="space-y-2 rounded-xl border border-gray-100 p-4">
                      {custom.environment.variables.map((item, index) => (
                        <div
                          key={index}
                          className="grid grid-cols-2 gap-3 text-sm"
                        >
                          <dt className="break-all font-mono text-gray-600">
                            {item.name}
                          </dt>
                          <dd className="whitespace-pre-wrap break-all font-mono text-gray-900">
                            {item.value === ""
                              ? "（空字符串）"
                              : (item.value ?? "—")}
                          </dd>
                        </div>
                      ))}
                    </dl>
                  ) : (
                    <p className="text-sm text-gray-500">暂未配置环境变量</p>
                  )}
                </section>
              )}

              {custom && (
                <section>
                  <h3 className="mb-3 text-sm font-semibold text-gray-900">
                    代码信息
                  </h3>
                  <dl className="grid grid-cols-1 gap-4 rounded-xl border border-gray-100 p-4 sm:grid-cols-2">
                    <DetailField
                      label="代码包"
                      value={custom.codePackageInfo?.fileName}
                    />
                    <DetailField
                      label="语言"
                      value={custom.artifact?.code?.languageRuntime}
                    />
                    <DetailField
                      label="启动入口"
                      value={custom.artifact?.code?.entrypoint}
                      mono
                    />
                    <DetailField label="创建方式" value={custom.createMode} />
                  </dl>
                </section>
              )}
            </div>
          )}
        </div>

        <div className="flex justify-end gap-2 border-t px-6 py-4">
          {canEdit && detail && detail.type !== "ExternalAgent" && (
            <Button
              type="button"
              variant="outline"
              onClick={() => void beginEdit()}
            >
              <Pencil className="mr-1.5 h-4 w-4" />
              编辑
            </Button>
          )}
          {onChat && (
            <Button type="button" onClick={onChat}>
              <MessageCircle className="mr-1.5 h-4 w-4" />
              对话
            </Button>
          )}
          <Button type="button" variant="outline" onClick={onClose}>
            关闭
          </Button>
        </div>
      </aside>

      {canEdit && editing && detail && detail.type !== "ExternalAgent" && (
        <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/30 p-4">
          <div className="flex max-h-[90vh] w-full max-w-3xl flex-col rounded-2xl bg-white shadow-2xl">
            <div className="flex items-center justify-between border-b px-6 py-4">
              <div>
                <h3 className="text-lg font-semibold text-gray-900">
                  编辑 Agent
                </h3>
                <p className="mt-1 text-xs text-gray-500">
                  修改普通用户可见的基础配置
                </p>
              </div>
              <button
                type="button"
                className="rounded-lg p-2 text-gray-400 hover:bg-gray-100"
                onClick={() => setEditing(false)}
                aria-label="关闭编辑"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="min-h-0 flex-1 space-y-5 overflow-y-auto p-6">
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  名称
                </label>
                <Input
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  maxLength={128}
                />
              </div>
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  描述
                </label>
                <textarea
                  value={description}
                  onChange={(event) => setDescription(event.target.value)}
                  maxLength={1024}
                  className="min-h-24 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
                />
              </div>
              <AgentNetworkAccessFields
                value={effectiveNetwork}
                vpcEnabled={vpcAccess.enabled}
                vpcDisabledReason={workspaceNetworkError || vpcAccess.reason}
                onRetry={
                  workspaceNetworkError ? reloadWorkspaceDetail : undefined
                }
                onChange={(value) => {
                  setNetwork(value);
                  setNetworkEdited(true);
                }}
              />
              {detail.type === "CustomAgent" && (
                <>
                  <AgentComputeClassSelect
                    value={customComputeClass}
                    onChange={setCustomComputeClass}
                  />
                  <EnvironmentVariablesEditor
                    variables={environmentVariables}
                    onChange={(variables) => {
                      setEnvironmentVariables(variables);
                      setEnvironmentEdited(true);
                    }}
                  />
                </>
              )}
              {detail.type === "ManagedAgent" && (
                <>
                  <div>
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      系统指令
                    </label>
                    <textarea
                      value={instruction}
                      onChange={(event) => setInstruction(event.target.value)}
                      className="min-h-40 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
                    />
                  </div>
                  <PromptVariablesEditor
                    variables={promptVariables}
                    onChange={setPromptVariables}
                  />
                  {editOptionsLoading ? (
                    <p className="flex items-center gap-2 text-sm text-gray-500">
                      <RefreshCw className="h-4 w-4 animate-spin" />
                      正在加载模型、工具和 Skill...
                    </p>
                  ) : editOptionsError ? (
                    <p className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">
                      {editOptionsError}
                      。仍可保存基础信息，现有能力配置不会被修改。
                    </p>
                  ) : (
                    <>
                      <div>
                        <label className="mb-2 block text-sm font-medium text-gray-900">
                          模型
                        </label>
                        {usesModelConnection ? (
                          <select
                            value={selectedModelId}
                            onChange={(event) =>
                              setSelectedModelId(event.target.value)
                            }
                            className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm"
                          >
                            {models.map((model) => (
                              <option key={model.modelId} value={model.modelId}>
                                {model.modelName}
                              </option>
                            ))}
                          </select>
                        ) : (
                          <p className="text-sm text-gray-700">
                            {detail.model?.modelName || "—"}
                          </p>
                        )}
                      </div>
                      <div className="space-y-5">
                        <AgentMcpBindings
                          servers={toolServers}
                          values={selectedToolNames}
                          onChange={setSelectedToolNames}
                        />
                        <EditAssetList
                          label="Skill"
                          options={skillOptions}
                          values={selectedSkillNames}
                          onChange={setSelectedSkillNames}
                        />
                      </div>
                    </>
                  )}
                </>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t px-6 py-4">
              <Button
                type="button"
                variant="outline"
                disabled={saving}
                onClick={() => setEditing(false)}
              >
                取消
              </Button>
              <Button
                type="button"
                disabled={saving}
                onClick={() => void save()}
              >
                {saving ? "保存中..." : "保存"}
              </Button>
            </div>
          </div>
        </div>
      )}
    </>
  );
};

const EditAssetList: React.FC<{
  label: string;
  options: string[];
  values: string[];
  onChange: (values: string[]) => void;
}> = ({ label, options, values, onChange }) => (
  <div>
    <div className="mb-2 flex items-center justify-between">
      <label className="text-sm font-medium text-gray-900">{label}</label>
      <span className="text-xs text-gray-500">已选 {values.length}</span>
    </div>
    {options.length === 0 ? (
      <p className="rounded-lg border border-dashed border-gray-200 px-3 py-5 text-center text-xs text-gray-500">
        暂无可选项
      </p>
    ) : (
      <div className="max-h-44 space-y-1 overflow-y-auto rounded-lg border border-gray-200 p-2">
        {[...options]
          .sort((left, right) => left.localeCompare(right))
          .map((option) => {
            const checked = values.includes(option);
            return (
              <label
                key={option}
                className="flex cursor-pointer items-center gap-2 rounded-md px-2 py-1.5 text-sm hover:bg-gray-50"
              >
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={() =>
                    onChange(
                      checked
                        ? values.filter((value) => value !== option)
                        : [...values, option],
                    )
                  }
                  className="h-4 w-4 rounded border-gray-300 text-indigo-600"
                />
                <span className="min-w-0 flex-1 truncate" title={option}>
                  {option}
                </span>
              </label>
            );
          })}
      </div>
    )}
  </div>
);
