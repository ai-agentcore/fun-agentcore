import {
  PromptVariablesEditor,
  type PromptVariableDraft,
} from "../components/PromptVariablesEditor";
import React, { useEffect, useMemo, useState } from "react";
import {
  ArrowLeft,
  Bot,
  Boxes,
  Brain,
  ExternalLink,
  RefreshCw,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  createCustomAgent,
  createManagedAgent,
  type AgentCoreAgentType,
  type AgentCoreAdvancedConfigurationInput,
  type AgentCoreNetworkInput,
  type AgentCoreRuntimeConfigInput,
} from "../api/agentCoreAgents";
import {
  listAgentCoreAcrImageTags,
  listAgentCoreAcrInstances,
  listAgentCoreAcrRepositories,
  type AgentCoreAcrImageTag,
  type AgentCoreAcrInstance,
  type AgentCoreAcrRepository,
} from "../api/agentCoreAcr";
import {
  getAgentAdvancedSettings,
  type AgentAdvancedSettings,
  type ConfigurableAgentType,
} from "../api/agentCoreAgentSettings";
import {
  listAgentCoreModelConnections,
  listAgentCoreModels,
  type AgentCoreModelConnection,
  type AgentCoreModel,
} from "../api/agentCoreModels";
import { listAgentCoreMemoryStores } from "../api/agentCoreMemories";
import {
  getAgentCoreSkill,
  listAgentCoreMcpServers,
  listAgentCoreSkills,
  type AgentCoreMcpServer,
  type AgentCoreSkillSummary,
} from "../api/agentCoreTools";
import { Button } from "../components/ui/button";
import { AgentMcpBindings } from "../components/AgentMcpBindings";
import { AgentNetworkAccessFields } from "../components/AgentNetworkAccessFields";
import { Input } from "../components/ui/input";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useWorkspaceDetail } from "../hooks/useWorkspaceDetail";
import {
  agentNetworkForWorkspace,
  workspaceVpcAccess,
} from "../utils/agentNetworkAccess";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import {
  buildAgentMemoryCatalog,
  type AgentMemoryOption,
  type AgentMemoryUnavailableReason,
} from "../utils/agentMemoryCatalog";
import { buildAgentSkillReferences } from "../utils/agentSkillReferences";
import { EnvironmentVariablesEditor } from "../components/EnvironmentVariablesEditor";
import { AgentComputeClassSelect } from "../components/AgentComputeClassSelect";
import type { AgentComputeClass } from "../utils/agentComputeClass";
import {
  agentEnvironmentVariables,
  environmentVariablesError,
  type EnvironmentVariableDraft,
} from "../utils/agentEnvironment";

type ContainerImageSource = "enterprise" | "custom";
type SessionType =
  | "DISABLED"
  | "AFFINITY"
  | "ISOLATED_COOKIE"
  | "ISOLATED_HEADER_FIELD";
type VisibleAgentType = Exclude<AgentCoreAgentType, "ExternalAgent">;

function acrRepositoryValue(repository: AgentCoreAcrRepository): string {
  return JSON.stringify([
    repository.repoId ?? "",
    repository.repoNamespace ?? "",
    repository.repoName ?? "",
  ]);
}

const TYPE_OPTIONS: Array<{
  type: VisibleAgentType;
  label: string;
  description: string;
  Icon: typeof Bot;
}> = [
  {
    type: "ManagedAgent",
    label: "托管 Harness",
    description: "配置模型、提示词和工具，快速构建 Agent。",
    Icon: Bot,
  },
  {
    type: "CustomAgent",
    label: "自定义镜像",
    description: "使用已有镜像运行 Agent，灵活实现业务逻辑。",
    Icon: Boxes,
  },
];

export const CreateAgent: React.FC = () => {
  const navigate = useNavigate();
  const { showSuccess, showError } = useAlert();
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const {
    workspace: workspaceDetail,
    loading: workspaceNetworkLoading,
    error: workspaceNetworkError,
    reload: reloadWorkspaceDetail,
  } = useWorkspaceDetail(workspaceId, !workspacesLoading);
  const [type, setType] = useState<VisibleAgentType>("ManagedAgent");
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [instruction, setInstruction] = useState("");
  const [computeClass, setComputeClass] =
    useState<AgentComputeClass>("INTERACTIVE");
  const [sessionType, setSessionType] = useState<SessionType>("DISABLED");
  const [sessionHeaderName, setSessionHeaderName] = useState("");

  const [modelConnections, setModelConnections] = useState<
    AgentCoreModelConnection[]
  >([]);
  const [models, setModels] = useState<AgentCoreModel[]>([]);
  const [modelsLoading, setModelsLoading] = useState(false);
  const [modelsError, setModelsError] = useState<string | null>(null);
  const [selectedModelConnectionId, setSelectedModelConnectionId] =
    useState("");
  const [selectedModelId, setSelectedModelId] = useState("");
  const [promptVariables, setPromptVariables] = useState<PromptVariableDraft[]>(
    [],
  );
  const [mcpServers, setMcpServers] = useState<AgentCoreMcpServer[]>([]);
  const [memories, setMemories] = useState<AgentMemoryOption[]>([]);
  const [skills, setSkills] = useState<AgentCoreSkillSummary[]>([]);
  const [selectedToolNames, setSelectedToolNames] = useState<string[]>([]);
  const [selectedMemoryMcpNames, setSelectedMemoryMcpNames] = useState<
    string[]
  >([]);
  const [selectedSkillNames, setSelectedSkillNames] = useState<string[]>([]);
  const [assetsLoading, setAssetsLoading] = useState(false);
  const [assetsError, setAssetsError] = useState<string | null>(null);
  const [imageSource, setImageSource] =
    useState<ContainerImageSource>("enterprise");
  const [acrInstances, setAcrInstances] = useState<AgentCoreAcrInstance[]>([]);
  const [acrRepositories, setAcrRepositories] = useState<
    AgentCoreAcrRepository[]
  >([]);
  const [acrImageTags, setAcrImageTags] = useState<AgentCoreAcrImageTag[]>([]);
  const [selectedAcrInstanceId, setSelectedAcrInstanceId] = useState("");
  const [selectedAcrRepository, setSelectedAcrRepository] = useState("");
  const [selectedAcrImageTag, setSelectedAcrImageTag] = useState("");
  const [acrInstancesLoading, setAcrInstancesLoading] = useState(false);
  const [acrRepositoriesLoading, setAcrRepositoriesLoading] = useState(false);
  const [acrImageTagsLoading, setAcrImageTagsLoading] = useState(false);
  const [imageCatalogError, setImageCatalogError] = useState<string | null>(
    null,
  );
  const [customImage, setCustomImage] = useState("");
  const [customImageUsername, setCustomImageUsername] = useState("");
  const [customImagePassword, setCustomImagePassword] = useState("");
  const [containerEntrypoint, setContainerEntrypoint] = useState("");
  const [environmentVariables, setEnvironmentVariables] = useState<
    EnvironmentVariableDraft[]
  >([]);
  const [port, setPort] = useState("8080");
  const [submitting, setSubmitting] = useState(false);
  const [advancedSettings, setAdvancedSettings] =
    useState<AgentAdvancedSettings | null>(null);
  const [advancedSettingsLoading, setAdvancedSettingsLoading] = useState(false);
  const [advancedSettingsError, setAdvancedSettingsError] = useState<
    string | null
  >(null);
  const [network, setNetwork] = useState<AgentCoreNetworkInput>({
    accessInternet: { enabled: true },
    accessVpc: { enabled: false },
  });
  const vpcAccess = workspaceVpcAccess(
    workspaceDetail,
    workspaceNetworkLoading || workspacesLoading,
  );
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
  useEffect(() => {
    setNetwork((current) =>
      current.accessVpc?.enabled
        ? agentNetworkForWorkspace(current, false)
        : current,
    );
  }, [workspaceId]);
  const [selectedLoggingOptionId, setSelectedLoggingOptionId] = useState("");
  const [selectedOssMountOptionId, setSelectedOssMountOptionId] = useState("");
  const [selectedAgenticFsMountOptionId, setSelectedAgenticFsMountOptionId] =
    useState("");
  const beginWorkspaceRequest = useScopedRequestGuard(workspaceId ?? "");
  const beginAgentTypeRequest = useScopedRequestGuard(
    `${workspaceId ?? ""}:${type}`,
  );

  useEffect(() => {
    const isCurrent = beginWorkspaceRequest("models");
    setModelConnections([]);
    setModels([]);
    setSelectedModelConnectionId("");
    setSelectedModelId("");
    if (!workspaceId) {
      setModelsLoading(false);
      setModelsError(null);
      return;
    }
    setModelsLoading(true);
    setModelsError(null);
    Promise.all([
      listAgentCoreModelConnections(workspaceId),
      listAgentCoreModels(workspaceId),
    ])
      .then(([connections, items]) => {
        if (!isCurrent()) return;
        setModelConnections(connections);
        setModels(items);
        const firstConnection =
          connections.find((connection) =>
            items.some((item) => item.connectionId === connection.connectionId),
          ) ?? connections[0];
        const connectionId = firstConnection?.connectionId || "";
        setSelectedModelConnectionId(connectionId);
        setSelectedModelId(
          items.find((item) => item.connectionId === connectionId)?.modelId ||
            "",
        );
      })
      .catch((reason: unknown) => {
        if (isCurrent()) {
          setModelsError(
            reason instanceof Error ? reason.message : "加载模型连接和模型失败",
          );
        }
      })
      .finally(() => {
        if (isCurrent()) setModelsLoading(false);
      });
  }, [beginWorkspaceRequest, workspaceId]);

  useEffect(() => {
    const isCurrent = beginAgentTypeRequest("assets");
    setSelectedToolNames([]);
    setSelectedMemoryMcpNames([]);
    setSelectedSkillNames([]);
    setMcpServers([]);
    setMemories([]);
    setSkills([]);
    if (!workspaceId || type !== "ManagedAgent") {
      setAssetsLoading(false);
      setAssetsError(null);
      return;
    }
    setAssetsLoading(true);
    setAssetsError(null);
    Promise.all([
      listAgentCoreMcpServers(workspaceId),
      listAgentCoreSkills(workspaceId),
      listAgentCoreMemoryStores(workspaceId),
    ])
      .then(([servers, skillItems, memoryStores]) => {
        if (!isCurrent()) return;
        setMcpServers(servers.filter((item) => item.officialTag !== "MEMORY"));
        setMemories(buildAgentMemoryCatalog(memoryStores, servers));
        setSkills(skillItems);
      })
      .catch((reason: unknown) => {
        if (isCurrent()) {
          setMcpServers([]);
          setMemories([]);
          setSkills([]);
          setAssetsError(
            reason instanceof Error
              ? reason.message
              : "加载工具、Skill 和记忆失败",
          );
        }
      })
      .finally(() => {
        if (isCurrent()) setAssetsLoading(false);
      });
  }, [beginAgentTypeRequest, type, workspaceId]);

  useEffect(() => {
    const isCurrent = beginAgentTypeRequest("advanced-settings");
    setSelectedLoggingOptionId("");
    setSelectedOssMountOptionId("");
    setSelectedAgenticFsMountOptionId("");
    setAdvancedSettings(null);
    if (!workspaceId) {
      setAdvancedSettingsLoading(false);
      setAdvancedSettingsError(null);
      return;
    }
    setAdvancedSettingsLoading(true);
    setAdvancedSettingsError(null);
    getAgentAdvancedSettings(workspaceId, type as ConfigurableAgentType)
      .then((settings) => {
        if (isCurrent()) setAdvancedSettings(settings);
      })
      .catch((reason: unknown) => {
        if (isCurrent()) {
          setAdvancedSettings(null);
          setAdvancedSettingsError(
            reason instanceof Error ? reason.message : "加载高级配置失败",
          );
        }
      })
      .finally(() => {
        if (isCurrent()) setAdvancedSettingsLoading(false);
      });
  }, [beginAgentTypeRequest, type, workspaceId]);

  useEffect(() => {
    let active = true;
    setAcrInstances([]);
    setSelectedAcrInstanceId("");
    setImageCatalogError(null);
    if (
      !workspaceId ||
      type !== "CustomAgent" ||
      imageSource !== "enterprise"
    ) {
      setAcrInstancesLoading(false);
      return () => {
        active = false;
      };
    }
    setAcrInstancesLoading(true);
    listAgentCoreAcrInstances(workspaceId)
      .then((items) => {
        if (!active) return;
        setAcrInstances(items);
        setSelectedAcrInstanceId(items[0]?.instanceId ?? "");
      })
      .catch((reason: unknown) => {
        if (!active) return;
        setImageCatalogError(
          reason instanceof Error ? reason.message : "加载企业版镜像实例失败",
        );
      })
      .finally(() => {
        if (active) setAcrInstancesLoading(false);
      });
    return () => {
      active = false;
    };
  }, [imageSource, type, workspaceId]);

  useEffect(() => {
    let active = true;
    setAcrRepositories([]);
    setSelectedAcrRepository("");
    setAcrImageTags([]);
    setSelectedAcrImageTag("");
    if (
      !workspaceId ||
      type !== "CustomAgent" ||
      imageSource === "custom" ||
      (imageSource === "enterprise" && !selectedAcrInstanceId)
    ) {
      setAcrRepositoriesLoading(false);
      return () => {
        active = false;
      };
    }
    setAcrRepositoriesLoading(true);
    setImageCatalogError(null);
    listAgentCoreAcrRepositories(workspaceId, {
      instanceType: imageSource,
      ...(imageSource === "enterprise"
        ? { instanceId: selectedAcrInstanceId }
        : {}),
    })
      .then((items) => {
        if (!active) return;
        setAcrRepositories(items);
        setSelectedAcrRepository(items[0] ? acrRepositoryValue(items[0]) : "");
      })
      .catch((reason: unknown) => {
        if (!active) return;
        setImageCatalogError(
          reason instanceof Error ? reason.message : "加载镜像仓库失败",
        );
      })
      .finally(() => {
        if (active) setAcrRepositoriesLoading(false);
      });
    return () => {
      active = false;
    };
  }, [imageSource, selectedAcrInstanceId, type, workspaceId]);

  const selectedAcrRepositoryItem = useMemo(
    () =>
      acrRepositories.find(
        (repository) =>
          acrRepositoryValue(repository) === selectedAcrRepository,
      ),
    [acrRepositories, selectedAcrRepository],
  );

  useEffect(() => {
    let active = true;
    setAcrImageTags([]);
    setSelectedAcrImageTag("");
    if (
      !workspaceId ||
      type !== "CustomAgent" ||
      imageSource === "custom" ||
      !selectedAcrRepositoryItem
    ) {
      setAcrImageTagsLoading(false);
      return () => {
        active = false;
      };
    }
    setAcrImageTagsLoading(true);
    setImageCatalogError(null);
    listAgentCoreAcrImageTags(workspaceId, {
      instanceType: imageSource,
      ...(imageSource === "enterprise"
        ? {
            instanceId: selectedAcrInstanceId,
            repoId: selectedAcrRepositoryItem.repoId,
          }
        : {
            repoNamespace: selectedAcrRepositoryItem.repoNamespace,
            repoName: selectedAcrRepositoryItem.repoName,
          }),
    })
      .then((items) => {
        if (!active) return;
        setAcrImageTags(items);
        setSelectedAcrImageTag(items[0]?.tag ?? "");
      })
      .catch((reason: unknown) => {
        if (!active) return;
        setImageCatalogError(
          reason instanceof Error ? reason.message : "加载镜像版本失败",
        );
      })
      .finally(() => {
        if (active) setAcrImageTagsLoading(false);
      });
    return () => {
      active = false;
    };
  }, [
    imageSource,
    selectedAcrInstanceId,
    selectedAcrRepositoryItem,
    type,
    workspaceId,
  ]);

  const modelsForSelectedConnection = useMemo(
    () =>
      models.filter(
        (model) => model.connectionId === selectedModelConnectionId,
      ),
    [models, selectedModelConnectionId],
  );

  const selectedModel = useMemo(
    () =>
      modelsForSelectedConnection.find(
        (model) => model.modelId === selectedModelId,
      ),
    [modelsForSelectedConnection, selectedModelId],
  );

  const runtime = (): AgentCoreRuntimeConfigInput => ({
    compute: {
      computeClass: type === "CustomAgent" ? computeClass : "INTERACTIVE",
    },
    sessionPolicy: {
      type: sessionType,
      ...(sessionType === "ISOLATED_HEADER_FIELD" && sessionHeaderName.trim()
        ? { headerName: sessionHeaderName.trim() }
        : {}),
    },
  });

  const selectedAdvancedConfiguration =
    (): AgentCoreAdvancedConfigurationInput => {
      const logging = advancedSettings?.loggingOptions.find(
        (option) => option.id === selectedLoggingOptionId,
      );
      const ossMount = advancedSettings?.ossMountOptions.find(
        (option) => option.id === selectedOssMountOptionId,
      );
      const agenticFsMount = advancedSettings?.agenticFsMountOptions.find(
        (option) => option.id === selectedAgenticFsMountOptionId,
      );
      return {
        ...(type === "CustomAgent" && logging
          ? {
              logging: {
                sls: { project: logging.project, logstore: logging.logstore },
              },
            }
          : {}),
        ...(ossMount ? { ossMounts: ossMount.mounts } : {}),
        ...(agenticFsMount ? { agenticFsMounts: agenticFsMount.mounts } : {}),
      };
    };

  const validate = (): string | null => {
    if (!workspaceId) return "请先选择有权限的工作空间";
    if (!name.trim()) return "请输入 Agent 名称";
    if (
      !effectiveNetwork.accessInternet?.enabled &&
      !effectiveNetwork.accessVpc?.enabled
    ) {
      return "公网访问和 VPC 访问至少开启一项";
    }
    if (sessionType === "ISOLATED_HEADER_FIELD" && !sessionHeaderName.trim()) {
      return "隔离 Header 会话策略需要填写 Header 名称";
    }
    if (type === "ManagedAgent" && !selectedModel) {
      return selectedModelConnectionId
        ? "请选择模型；如无可用模型，请联系管理员准备模型资源"
        : "请选择模型连接";
    }
    if (type === "ManagedAgent") {
      const names = promptVariables.map((item) => item.name.trim());
      if (names.some((item) => !item)) return "提示词变量名称不能为空";
      if (new Set(names).size !== names.length) return "提示词变量名称不能重复";
    }
    if (type === "CustomAgent") {
      const environmentError = environmentVariablesError(environmentVariables);
      if (environmentError) return environmentError;
      if (imageSource === "enterprise" && !selectedAcrInstanceId) {
        return "请选择企业版镜像实例";
      }
      if (imageSource !== "custom" && !selectedAcrRepositoryItem) {
        return "请选择镜像仓库";
      }
      if (imageSource !== "custom" && !selectedAcrImageTag) {
        return "请选择镜像版本";
      }
      if (imageSource === "custom" && !customImage.trim()) {
        return "请输入完整的自定义镜像地址";
      }
      if (
        imageSource === "custom" &&
        Boolean(customImageUsername.trim()) !== Boolean(customImagePassword)
      ) {
        return "自定义镜像用户名和密码必须同时填写或同时留空";
      }
      const parsedPort = Number(port);
      if (
        !Number.isInteger(parsedPort) ||
        parsedPort < 1 ||
        parsedPort > 65535
      ) {
        return "端口必须是 1 到 65535 的整数";
      }
    }
    return null;
  };

  const submit = async () => {
    const validationError = validate();
    if (validationError) {
      showError({ message: validationError });
      return;
    }
    if (!workspaceId) return;

    const isCurrent = beginAgentTypeRequest("create");
    setSubmitting(true);
    try {
      if (type === "ManagedAgent") {
        const toolNames = [
          ...new Set([...selectedToolNames, ...selectedMemoryMcpNames]),
        ];
        const skillReferences = await buildAgentSkillReferences(
          selectedSkillNames,
          skills,
          (skillName) => getAgentCoreSkill(workspaceId, skillName),
        );
        if (!isCurrent()) return;
        await createManagedAgent(workspaceId, {
          name: name.trim(),
          description: description.trim() || undefined,
          harness: { type: "qwenpaw" },
          model: {
            modelConnectionId: selectedModel!.connectionId,
            modelName: selectedModel!.modelName,
          },
          instruction: instruction.trim() || undefined,
          promptVariables: promptVariables.map((variable) => ({
            name: variable.name.trim(),
            defaultValue: variable.defaultValue.trim() || undefined,
            description: variable.description.trim() || undefined,
          })),
          tools: toolNames.map((toolName) => ({
            name: toolName,
            type: "MCP",
          })),
          skills: skillReferences,
          runtime: runtime(),
          network: effectiveNetwork,
          ...selectedAdvancedConfiguration(),
        });
      } else {
        const isCustomImage = imageSource === "custom";
        await createCustomAgent(workspaceId, {
          name: name.trim(),
          description: description.trim() || undefined,
          artifact: {
            port: Number(port),
            container: isCustomImage
              ? {
                  type: "custom",
                  entrypoint: containerEntrypoint.trim() || undefined,
                }
              : {
                  type: "acr",
                  namespace: selectedAcrRepositoryItem!.repoNamespace,
                  repo: selectedAcrRepositoryItem!.repoName,
                  tag: selectedAcrImageTag,
                  ...(imageSource === "enterprise"
                    ? { instanceId: selectedAcrInstanceId }
                    : {}),
                  entrypoint: containerEntrypoint.trim() || undefined,
                },
          },
          ...(isCustomImage
            ? {
                customImage: {
                  image: customImage.trim(),
                  pullNetwork: { type: "public" },
                  ...(customImageUsername.trim()
                    ? {
                        username: customImageUsername.trim(),
                        password: customImagePassword,
                      }
                    : {}),
                },
              }
            : {
                useImageCache: false,
              }),
          runtime: runtime(),
          network: effectiveNetwork,
          protocol: [{ type: "agui" }],
          ...(environmentVariables.length
            ? {
                environment: {
                  variables: agentEnvironmentVariables(environmentVariables),
                },
              }
            : {}),
          ...selectedAdvancedConfiguration(),
        });
      }
      showSuccess("Agent 创建成功");
      navigate("/my-agents");
    } catch (reason) {
      const options = errorToModalOptions(reason);
      if (options) showError(options);
    } finally {
      setSubmitting(false);
    }
  };

  const showsRuntimeConfig = false;
  const requiresPlatformModel = type === "ManagedAgent";

  return (
    <div className="flex h-[calc(100vh-3.5rem)] flex-col bg-gray-50">
      <header className="border-b border-gray-200 bg-white px-6 py-4">
        <div className="flex items-center gap-4">
          <button
            type="button"
            onClick={() => navigate("/my-agents")}
            className="rounded-lg p-2 hover:bg-gray-50"
            aria-label="返回"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div>
            <h1 className="text-xl font-semibold text-gray-900">创建 Agent</h1>
            <p className="mt-1 text-sm text-gray-500">
              选择托管 Harness 或自定义镜像创建 Agent
            </p>
          </div>
        </div>
      </header>

      <main className="min-h-0 flex-1 overflow-y-auto p-6 md:p-8">
        <div className="mx-auto max-w-4xl space-y-5">
          <section className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {TYPE_OPTIONS.map((option) => (
              <button
                key={option.type}
                type="button"
                onClick={() => setType(option.type)}
                className={`rounded-2xl border p-4 text-left transition-all ${
                  type === option.type
                    ? "border-indigo-400 bg-indigo-50 ring-2 ring-indigo-100"
                    : "border-gray-200 bg-white hover:border-indigo-200"
                }`}
              >
                <option.Icon className="h-5 w-5 text-indigo-600" />
                <h2 className="mt-3 font-semibold text-gray-900">
                  {option.label}
                </h2>
                <p className="mt-1 text-xs leading-5 text-gray-500">
                  {option.description}
                </p>
              </button>
            ))}
          </section>

          <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
            <h2 className="text-base font-semibold text-gray-900">基本信息</h2>
            <div className="mt-4">
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  名称 <span className="text-red-500">*</span>
                </label>
                <Input
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  placeholder="Agent 名称"
                />
              </div>
            </div>
            <div className="mt-4">
              <label className="mb-2 block text-sm font-medium text-gray-900">
                描述
              </label>
              <textarea
                value={description}
                onChange={(event) => setDescription(event.target.value)}
                className="min-h-20 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
              />
            </div>
            {type !== "CustomAgent" && (
              <>
                <div className="mt-4">
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    系统提示词
                  </label>
                  <textarea
                    value={instruction}
                    onChange={(event) => setInstruction(event.target.value)}
                    className="min-h-28 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
                  />
                </div>
                <PromptVariablesEditor
                  variables={promptVariables}
                  onChange={setPromptVariables}
                />
              </>
            )}
            <div className="mt-5 border-t border-gray-100 pt-5">
              <AgentNetworkAccessFields
                value={effectiveNetwork}
                onChange={setNetwork}
                vpcEnabled={vpcAccess.enabled}
                vpcDisabledReason={workspaceNetworkError || vpcAccess.reason}
                onRetry={
                  workspaceNetworkError ? reloadWorkspaceDetail : undefined
                }
              />
            </div>
          </section>

          {requiresPlatformModel && (
            <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-semibold text-gray-900">
                模型配置 <span className="text-red-500">*</span>
              </h2>
              {modelsLoading ? (
                <p className="mt-4 flex items-center gap-2 text-sm text-gray-500">
                  <RefreshCw className="h-4 w-4 animate-spin" /> 加载中...
                </p>
              ) : modelsError ? (
                <p className="mt-4 text-sm text-red-600">{modelsError}</p>
              ) : modelConnections.length === 0 ? (
                <p className="mt-4 text-sm text-amber-700">
                  当前工作空间没有可用模型连接，请联系管理员准备并分配模型资源。
                </p>
              ) : (
                <div className="mt-4 space-y-4">
                  <div className="rounded-xl border border-gray-200 p-4">
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      模型连接 <span className="text-red-500">*</span>
                    </label>
                    <select
                      value={selectedModelConnectionId}
                      onChange={(event) => {
                        const connectionId = event.target.value;
                        setSelectedModelConnectionId(connectionId);
                        setSelectedModelId(
                          models.find(
                            (model) => model.connectionId === connectionId,
                          )?.modelId || "",
                        );
                      }}
                      className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
                    >
                      {modelConnections.map((connection) => (
                        <option
                          key={connection.connectionId}
                          value={connection.connectionId}
                        >
                          {connection.name}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="rounded-xl border border-gray-200 p-4">
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      模型 <span className="text-red-500">*</span>
                    </label>
                    {modelsForSelectedConnection.length === 0 ? (
                      <p className="text-sm text-amber-700">
                        当前模型连接下没有可用模型。
                      </p>
                    ) : (
                      <select
                        value={selectedModelId}
                        onChange={(event) =>
                          setSelectedModelId(event.target.value)
                        }
                        className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
                      >
                        {modelsForSelectedConnection.map((model) => (
                          <option key={model.modelId} value={model.modelId}>
                            {model.modelName}
                          </option>
                        ))}
                      </select>
                    )}
                  </div>
                </div>
              )}
            </section>
          )}

          {type === "CustomAgent" && (
            <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-semibold text-gray-900">
                容器镜像 <span className="text-red-500">*</span>
              </h2>
              <p className="mt-1 text-xs text-gray-500">
                从容器镜像服务选择镜像，或填写自定义镜像地址。
              </p>
              <div className="mt-4 space-y-4">
                <div>
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    镜像来源
                  </label>
                  <select
                    value={imageSource}
                    onChange={(event) =>
                      setImageSource(event.target.value as ContainerImageSource)
                    }
                    className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
                  >
                    <option value="enterprise">企业版容器镜像服务</option>
                    <option value="custom">自定义镜像</option>
                  </select>
                </div>

                {imageCatalogError && imageSource !== "custom" && (
                  <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-600">
                    {imageCatalogError}
                  </p>
                )}

                {imageSource === "enterprise" && (
                  <div>
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      镜像实例 <span className="text-red-500">*</span>
                    </label>
                    <select
                      value={selectedAcrInstanceId}
                      onChange={(event) =>
                        setSelectedAcrInstanceId(event.target.value)
                      }
                      disabled={acrInstancesLoading}
                      className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-50"
                    >
                      <option value="">
                        {acrInstancesLoading
                          ? "加载中..."
                          : acrInstances.length
                            ? "请选择镜像实例"
                            : "没有可用镜像实例"}
                      </option>
                      {acrInstances.map((instance) => (
                        <option
                          key={instance.instanceId}
                          value={instance.instanceId}
                        >
                          {instance.instanceName || instance.instanceId}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                {imageSource !== "custom" && (
                  <>
                    <div>
                      <label className="mb-2 block text-sm font-medium text-gray-900">
                        镜像仓库 <span className="text-red-500">*</span>
                      </label>
                      <select
                        value={selectedAcrRepository}
                        onChange={(event) =>
                          setSelectedAcrRepository(event.target.value)
                        }
                        disabled={acrRepositoriesLoading}
                        className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-50"
                      >
                        <option value="">
                          {acrRepositoriesLoading
                            ? "加载中..."
                            : acrRepositories.length
                              ? "请选择镜像仓库"
                              : "没有可用镜像仓库"}
                        </option>
                        {acrRepositories.map((repository) => (
                          <option
                            key={acrRepositoryValue(repository)}
                            value={acrRepositoryValue(repository)}
                          >
                            {[repository.repoNamespace, repository.repoName]
                              .filter(Boolean)
                              .join("/")}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="mb-2 block text-sm font-medium text-gray-900">
                        镜像版本 <span className="text-red-500">*</span>
                      </label>
                      <select
                        value={selectedAcrImageTag}
                        onChange={(event) =>
                          setSelectedAcrImageTag(event.target.value)
                        }
                        disabled={acrImageTagsLoading}
                        className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-50"
                      >
                        <option value="">
                          {acrImageTagsLoading
                            ? "加载中..."
                            : acrImageTags.length
                              ? "请选择镜像版本"
                              : "没有可用镜像版本"}
                        </option>
                        {acrImageTags.map((imageTag) => (
                          <option key={imageTag.tag} value={imageTag.tag}>
                            {imageTag.tag}
                          </option>
                        ))}
                      </select>
                    </div>
                  </>
                )}

                {imageSource === "custom" && (
                  <div className="space-y-4">
                    <div>
                      <label className="mb-2 block text-sm font-medium text-gray-900">
                        镜像地址 <span className="text-red-500">*</span>
                      </label>
                      <Input
                        value={customImage}
                        onChange={(event) => setCustomImage(event.target.value)}
                        placeholder="registry.example.com/team/agent:v1"
                      />
                    </div>
                    <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                      <div>
                        <label className="mb-2 block text-sm font-medium text-gray-900">
                          镜像仓库用户名
                        </label>
                        <Input
                          value={customImageUsername}
                          onChange={(event) =>
                            setCustomImageUsername(event.target.value)
                          }
                          autoComplete="off"
                        />
                      </div>
                      <div>
                        <label className="mb-2 block text-sm font-medium text-gray-900">
                          镜像仓库密码
                        </label>
                        <Input
                          type="password"
                          value={customImagePassword}
                          onChange={(event) =>
                            setCustomImagePassword(event.target.value)
                          }
                          autoComplete="new-password"
                        />
                      </div>
                    </div>
                  </div>
                )}

                <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                  <div>
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      服务端口 <span className="text-red-500">*</span>
                    </label>
                    <Input
                      value={port}
                      onChange={(event) => setPort(event.target.value)}
                    />
                  </div>
                  <div>
                    <label className="mb-2 block text-sm font-medium text-gray-900">
                      启动命令
                    </label>
                    <Input
                      value={containerEntrypoint}
                      onChange={(event) =>
                        setContainerEntrypoint(event.target.value)
                      }
                      placeholder="留空时使用镜像默认启动命令"
                    />
                  </div>
                </div>
                <div className="border-t border-gray-100 pt-5">
                  <AgentComputeClassSelect
                    value={computeClass}
                    onChange={setComputeClass}
                  />
                </div>
                <div className="border-t border-gray-100 pt-5">
                  <EnvironmentVariablesEditor
                    variables={environmentVariables}
                    onChange={setEnvironmentVariables}
                  />
                </div>
              </div>
            </section>
          )}

          {type === "ManagedAgent" && (
            <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-semibold text-gray-900">
                Agent 能力
              </h2>
              <p className="mt-1 text-xs text-gray-500">
                选择 Agent 可以使用的工具、知识库、Skill
                和记忆；知识库和记忆通过工具 接入，创建后仍可在详情中调整。
              </p>
              {assetsLoading ? (
                <p className="mt-4 flex items-center gap-2 text-sm text-gray-500">
                  <RefreshCw className="h-4 w-4 animate-spin" /> 加载中...
                </p>
              ) : assetsError ? (
                <p className="mt-4 text-sm text-red-600">{assetsError}</p>
              ) : (
                <div className="mt-5 space-y-4">
                  <AgentMcpBindings
                    servers={mcpServers}
                    values={selectedToolNames}
                    onChange={setSelectedToolNames}
                  />
                  <AssetCheckboxList
                    label="Skill"
                    emptyText="当前工作空间没有可用 Skill"
                    options={skills
                      .map((item) => item.name)
                      .filter((value): value is string => Boolean(value))}
                    values={selectedSkillNames}
                    onChange={setSelectedSkillNames}
                  />
                  <MemoryCheckboxList
                    options={memories}
                    values={selectedMemoryMcpNames}
                    onChange={setSelectedMemoryMcpNames}
                  />
                </div>
              )}
            </section>
          )}

          <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
            <h2 className="text-base font-semibold text-gray-900">高级配置</h2>
            <p className="mt-1 text-xs text-gray-500">
              可选择管理员为当前工作空间预先准备的配置；不选择则使用平台默认配置。
            </p>
            {advancedSettingsLoading ? (
              <p className="mt-4 flex items-center gap-2 text-sm text-gray-500">
                <RefreshCw className="h-4 w-4 animate-spin" /> 加载中...
              </p>
            ) : advancedSettingsError ? (
              <p className="mt-4 text-sm text-red-600">
                {advancedSettingsError}
              </p>
            ) : (
              <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-2">
                {type === "CustomAgent" && (
                  <AdvancedOptionSelect
                    label="SLS 日志"
                    value={selectedLoggingOptionId}
                    options={advancedSettings?.loggingOptions ?? []}
                    onChange={setSelectedLoggingOptionId}
                  />
                )}
                <AdvancedOptionSelect
                  label="OSS 挂载"
                  value={selectedOssMountOptionId}
                  options={advancedSettings?.ossMountOptions ?? []}
                  onChange={setSelectedOssMountOptionId}
                />
                <AdvancedOptionSelect
                  label="AgenticFS 挂载"
                  value={selectedAgenticFsMountOptionId}
                  options={advancedSettings?.agenticFsMountOptions ?? []}
                  onChange={setSelectedAgenticFsMountOptionId}
                />
              </div>
            )}
          </section>

          {showsRuntimeConfig && (
            <section className="rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-semibold text-gray-900">
                运行配置
              </h2>
              <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-2">
                <div>
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    Session Policy
                  </label>
                  <select
                    value={sessionType}
                    onChange={(event) =>
                      setSessionType(event.target.value as SessionType)
                    }
                    className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
                  >
                    <option value="DISABLED">DISABLED</option>
                    <option value="AFFINITY">AFFINITY</option>
                    <option value="ISOLATED_COOKIE">ISOLATED_COOKIE</option>
                    <option value="ISOLATED_HEADER_FIELD">
                      ISOLATED_HEADER_FIELD
                    </option>
                  </select>
                </div>
              </div>
              {sessionType === "ISOLATED_HEADER_FIELD" && (
                <div className="mt-4">
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    Header Name
                  </label>
                  <Input
                    value={sessionHeaderName}
                    onChange={(event) =>
                      setSessionHeaderName(event.target.value)
                    }
                  />
                </div>
              )}
            </section>
          )}

          <div className="flex justify-end gap-3 pb-6">
            <Button
              type="button"
              variant="outline"
              onClick={() => navigate("/my-agents")}
            >
              取消
            </Button>
            <Button
              type="button"
              className="bg-gray-900 text-white hover:bg-gray-800"
              disabled={
                submitting ||
                workspacesLoading ||
                modelsLoading ||
                assetsLoading ||
                advancedSettingsLoading ||
                !workspaceId
              }
              onClick={() => void submit()}
            >
              {submitting ? "创建中..." : "创建 Agent"}
            </Button>
          </div>
        </div>
      </main>
    </div>
  );
};

const MEMORY_UNAVAILABLE_TEXT: Record<AgentMemoryUnavailableReason, string> = {
  "store-unavailable": "当前记忆不可用，请前往记忆详情查看。",
  "not-enabled": "当前记忆未开启 MCP 服务，请前往启动。",
  ambiguous: "当前记忆的 MCP 关联异常，请前往记忆详情处理。",
  starting: "MCP 服务正在启动，请稍后刷新。",
  updating: "MCP 服务正在更新，请稍后刷新。",
  stopping: "MCP 服务正在关闭，请稍后刷新。",
  failed: "MCP 服务启动失败，请前往记忆详情处理。",
  inactive: "MCP 服务当前不可用，请前往记忆详情处理。",
  unknown: "MCP 服务当前不可用，请前往记忆详情查看。",
};

function openMemoryMcp(memoryStoreName: string): void {
  const url = new URL(window.location.href);
  url.hash = `/memory/${encodeURIComponent(memoryStoreName)}?tab=mcp`;
  window.open(url.toString(), "_blank", "noopener,noreferrer");
}

const MemoryCheckboxList: React.FC<{
  options: AgentMemoryOption[];
  values: string[];
  onChange: (values: string[]) => void;
}> = ({ options, values, onChange }) => {
  const sorted = [...options].sort((left, right) =>
    left.memoryStoreName.localeCompare(right.memoryStoreName),
  );
  return (
    <div>
      <div className="mb-2 flex items-center justify-between">
        <h3 className="flex items-center gap-1.5 text-sm font-medium text-gray-900">
          <Brain className="h-4 w-4 text-indigo-600" /> 记忆
        </h3>
        <span className="text-xs text-gray-500">已选 {values.length}</span>
      </div>
      {sorted.length === 0 ? (
        <p className="rounded-lg border border-dashed border-gray-200 px-3 py-6 text-center text-xs text-gray-500">
          当前工作空间没有记忆
        </p>
      ) : (
        <div className="max-h-56 space-y-1 overflow-y-auto rounded-lg border border-gray-200 p-2">
          {sorted.map((option) => {
            const selectable = Boolean(
              option.mcpName && !option.unavailableReason,
            );
            const checked = Boolean(
              option.mcpName && values.includes(option.mcpName),
            );
            return (
              <div
                key={option.memoryStoreName}
                className={`rounded-md px-2 py-2 text-sm ${
                  selectable ? "hover:bg-gray-50" : "bg-gray-50/70"
                }`}
              >
                <div className="flex items-start gap-2">
                  <input
                    type="checkbox"
                    checked={checked}
                    disabled={!selectable}
                    onChange={() => {
                      if (!option.mcpName || !selectable) return;
                      onChange(
                        checked
                          ? values.filter((value) => value !== option.mcpName)
                          : [...values, option.mcpName],
                      );
                    }}
                    className="mt-0.5 h-4 w-4 rounded border-gray-300 text-indigo-600"
                    aria-label={`选择记忆 ${option.memoryStoreName}`}
                  />
                  <div className="min-w-0 flex-1">
                    <p
                      className={`truncate ${
                        selectable ? "text-gray-900" : "text-gray-500"
                      }`}
                      title={option.memoryStoreName}
                    >
                      {option.memoryStoreName}
                    </p>
                    {option.unavailableReason && (
                      <p className="mt-1 text-xs leading-5 text-amber-700">
                        {MEMORY_UNAVAILABLE_TEXT[option.unavailableReason]}
                      </p>
                    )}
                  </div>
                  {option.unavailableReason && (
                    <button
                      type="button"
                      className="flex shrink-0 items-center gap-1 text-xs font-medium text-indigo-600 hover:text-indigo-800"
                      onClick={() => openMemoryMcp(option.memoryStoreName)}
                    >
                      {option.unavailableReason === "not-enabled"
                        ? "前往启动"
                        : "前往查看"}
                      <ExternalLink className="h-3 w-3" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
      <p className="mt-2 text-xs leading-5 text-gray-500">
        只有已开启且状态正常的记忆 MCP 服务可以绑定。
      </p>
    </div>
  );
};

const AdvancedOptionSelect: React.FC<{
  label: string;
  value: string;
  options: Array<{ id: string; name: string }>;
  onChange: (value: string) => void;
}> = ({ label, value, options, onChange }) => (
  <div>
    <label className="mb-2 block text-sm font-medium text-gray-900">
      {label}
    </label>
    <select
      value={value}
      onChange={(event) => onChange(event.target.value)}
      className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
    >
      <option value="">使用平台默认配置</option>
      {options.map((option) => (
        <option key={option.id} value={option.id}>
          {option.name}
        </option>
      ))}
    </select>
  </div>
);

const AssetCheckboxList: React.FC<{
  label: string;
  emptyText: string;
  options: string[];
  values: string[];
  onChange: (values: string[]) => void;
}> = ({ label, emptyText, options, values, onChange }) => {
  const uniqueOptions = [...new Set(options)].sort((left, right) =>
    left.localeCompare(right),
  );
  return (
    <div>
      <div className="mb-2 flex items-center justify-between">
        <h3 className="text-sm font-medium text-gray-900">{label}</h3>
        <span className="text-xs text-gray-500">已选 {values.length}</span>
      </div>
      {uniqueOptions.length === 0 ? (
        <p className="rounded-lg border border-dashed border-gray-200 px-3 py-6 text-center text-xs text-gray-500">
          {emptyText}
        </p>
      ) : (
        <div className="max-h-56 space-y-1 overflow-y-auto rounded-lg border border-gray-200 p-2">
          {uniqueOptions.map((option) => {
            const checked = values.includes(option);
            return (
              <label
                key={option}
                className="flex cursor-pointer items-center gap-2 rounded-md px-2 py-2 text-sm hover:bg-gray-50"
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
};
