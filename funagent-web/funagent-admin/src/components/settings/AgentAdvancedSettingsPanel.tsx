import React, { useEffect, useState } from "react";
import { Loader2, Plus, Save, Trash2 } from "lucide-react";
import { toast } from "sonner";
import {
  type AgentAdvancedSettings,
  type AgentOssMountOption,
  type AgentSlsLoggingOption,
  type AgenticFsMountOption,
  type ConfigurableAgentType,
  fetchAgentAdvancedSettings,
  updateAgentAdvancedSettings,
} from "../../services/agentAdvancedSettings";
import {
  listResourceWorkspaces,
  type ResourceWorkspaceItem,
} from "../../services/resource";
import { Button } from "../ui/button";
import {
  AgenticFsMountFields,
  OssMountFields,
  SlsLoggingFields,
} from "./AgentAdvancedResourceFields";

const empty = (
  workspaceId = "",
  agentType: ConfigurableAgentType = "ManagedAgent",
): AgentAdvancedSettings => ({
  workspaceId,
  agentType,
  networkOptions: [],
  loggingOptions: [],
  ossMountOptions: [],
  agenticFsMountOptions: [],
});

const newId = (): string =>
  typeof crypto !== "undefined" && typeof crypto.randomUUID === "function"
    ? crypto.randomUUID()
    : `preset-${Date.now()}-${Math.random().toString(16).slice(2)}`;

const inputClass =
  "h-9 rounded-md border border-gray-300 bg-white px-3 text-sm outline-none focus:border-blue-400";

export const AgentAdvancedSettingsPanel: React.FC = () => {
  const [workspaces, setWorkspaces] = useState<ResourceWorkspaceItem[]>([]);
  const [workspaceId, setWorkspaceId] = useState("");
  const [agentType, setAgentType] =
    useState<ConfigurableAgentType>("ManagedAgent");
  const [settings, setSettings] = useState<AgentAdvancedSettings>(empty());
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [settingsReady, setSettingsReady] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    listResourceWorkspaces()
      .then((items) => {
        setWorkspaces(items);
        setWorkspaceId((current) => current || items[0]?.id || "");
      })
      .catch((reason: unknown) =>
        setError(reason instanceof Error ? reason.message : "加载工作空间失败"),
      )
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    let active = true;
    setSettingsReady(false);
    setSettings(empty(workspaceId, agentType));
    if (!workspaceId) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    fetchAgentAdvancedSettings(workspaceId, agentType)
      .then((value) => {
        if (active) {
          setSettings(value);
          setSettingsReady(true);
        }
      })
      .catch((reason: unknown) => {
        if (!active) return;
        setSettings(empty(workspaceId, agentType));
        setError(reason instanceof Error ? reason.message : "加载高级配置失败");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [agentType, workspaceId]);

  const save = async () => {
    if (!workspaceId || !settingsReady) return;
    setSaving(true);
    setError(null);
    try {
      const saved = await updateAgentAdvancedSettings(workspaceId, agentType, {
        networkOptions: settings.networkOptions,
        loggingOptions:
          agentType === "CustomAgent" ? settings.loggingOptions : [],
        ossMountOptions: settings.ossMountOptions,
        agenticFsMountOptions: settings.agenticFsMountOptions,
      });
      setSettings(saved);
      toast.success("Agent 高级配置已保存");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "保存高级配置失败");
    } finally {
      setSaving(false);
    }
  };

  const updateLogging = (
    index: number,
    patch: Partial<AgentSlsLoggingOption>,
  ) =>
    setSettings((current) => ({
      ...current,
      loggingOptions: current.loggingOptions.map((item, i) =>
        i === index ? { ...item, ...patch } : item,
      ),
    }));

  return (
    <div className="rounded-lg border border-gray-200 bg-white p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h3 className="text-lg font-semibold text-gray-900">
            Agent 可配置参数
          </h3>
          <p className="mt-1 text-sm text-gray-500">
            按工作空间和 Agent 类型维护用户创建 Agent 时可选择的预配置。
          </p>
        </div>
        <Button
          onClick={() => void save()}
          disabled={saving || loading || !workspaceId || !settingsReady}
        >
          {saving ? (
            <Loader2 className="mr-2 h-4 w-4 animate-spin" />
          ) : (
            <Save className="mr-2 h-4 w-4" />
          )}
          保存
        </Button>
      </div>

      <div className="mt-5 grid grid-cols-1 gap-4 md:grid-cols-2">
        <label className="text-sm text-gray-700">
          工作空间
          <select
            className={`${inputClass} mt-2 w-full`}
            value={workspaceId}
            disabled={saving}
            onChange={(event) => setWorkspaceId(event.target.value)}
          >
            {workspaces.length === 0 && <option value="">暂无工作空间</option>}
            {workspaces.map((workspace) => (
              <option key={workspace.id} value={workspace.id}>
                {workspace.name}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm text-gray-700">
          Agent 类型
          <select
            className={`${inputClass} mt-2 w-full`}
            value={agentType}
            disabled={saving}
            onChange={(event) =>
              setAgentType(event.target.value as ConfigurableAgentType)
            }
          >
            <option value="ManagedAgent">托管 Harness</option>
            <option value="CustomAgent">自定义镜像</option>
          </select>
        </label>
      </div>

      {error && (
        <p className="mt-4 rounded-md bg-red-50 p-3 text-sm text-red-600">
          {error}
        </p>
      )}
      {loading ? (
        <div className="flex items-center justify-center py-10 text-sm text-gray-500">
          <Loader2 className="mr-2 h-4 w-4 animate-spin" />
          加载中...
        </div>
      ) : workspaceId ? (
        <div key={`${workspaceId}:${agentType}`} className="mt-6 space-y-6">
          {agentType === "CustomAgent" && (
            <OptionSection
              title="SLS 日志"
              onAdd={() =>
                setSettings((current) => ({
                  ...current,
                  loggingOptions: [
                    ...current.loggingOptions,
                    { id: newId(), name: "", project: "", logstore: "" },
                  ],
                }))
              }
            >
              {settings.loggingOptions.map((option, index) => (
                <div
                  key={option.id}
                  className="space-y-3 rounded-lg border border-gray-200 p-3"
                >
                  <div className="flex gap-3">
                    <input
                      className={`${inputClass} flex-1`}
                      value={option.name}
                      placeholder="配置名称"
                      onChange={(event) =>
                        updateLogging(index, { name: event.target.value })
                      }
                    />
                    <DeleteButton
                      onClick={() =>
                        setSettings((current) => ({
                          ...current,
                          loggingOptions: current.loggingOptions.filter(
                            (_, i) => i !== index,
                          ),
                        }))
                      }
                    />
                  </div>
                  <SlsLoggingFields
                    option={option}
                    onChange={(patch) => updateLogging(index, patch)}
                  />
                </div>
              ))}
            </OptionSection>
          )}

          <OssOptions settings={settings} setSettings={setSettings} />
          <AgenticFsOptions
            settings={settings}
            setSettings={setSettings}
            vpcId={
              workspaces.find((workspace) => workspace.id === workspaceId)
                ?.networkConfiguration?.vpc?.enabled === false
                ? undefined
                : workspaces.find((workspace) => workspace.id === workspaceId)
                    ?.networkConfiguration?.vpc?.vpcId
            }
          />
        </div>
      ) : null}
    </div>
  );
};

const OptionSection: React.FC<
  React.PropsWithChildren<{ title: string; onAdd: () => void }>
> = ({ title, onAdd, children }) => (
  <section>
    <div className="mb-3 flex items-center justify-between">
      <h4 className="text-sm font-semibold text-gray-900">{title}</h4>
      <button
        type="button"
        onClick={onAdd}
        className="inline-flex items-center rounded-md border border-gray-300 px-3 py-1.5 text-xs text-gray-700 hover:bg-gray-50"
      >
        <Plus className="mr-1 h-3.5 w-3.5" />
        添加
      </button>
    </div>
    <div className="space-y-3">{children}</div>
  </section>
);

const DeleteButton: React.FC<{ onClick: () => void }> = ({ onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="rounded-md p-2 text-red-500 hover:bg-red-50"
    title="删除"
  >
    <Trash2 className="h-4 w-4" />
  </button>
);

const OssOptions: React.FC<{
  settings: AgentAdvancedSettings;
  setSettings: React.Dispatch<React.SetStateAction<AgentAdvancedSettings>>;
}> = ({ settings, setSettings }) => {
  const update = (index: number, option: AgentOssMountOption) =>
    setSettings((current) => ({
      ...current,
      ossMountOptions: current.ossMountOptions.map((item, i) =>
        i === index ? option : item,
      ),
    }));
  return (
    <OptionSection
      title="OSS 挂载"
      onAdd={() =>
        setSettings((current) => ({
          ...current,
          ossMountOptions: [
            ...current.ossMountOptions,
            {
              id: newId(),
              name: "",
              mounts: [
                { bucketName: "", path: "/", mountPath: "", readOnly: false },
              ],
            },
          ],
        }))
      }
    >
      {settings.ossMountOptions.map((option, index) => (
        <div key={option.id} className="rounded-lg border border-gray-200 p-3">
          <div className="flex gap-3">
            <input
              className={`${inputClass} flex-1`}
              value={option.name}
              placeholder="配置名称"
              onChange={(event) =>
                update(index, { ...option, name: event.target.value })
              }
            />
            <DeleteButton
              onClick={() =>
                setSettings((current) => ({
                  ...current,
                  ossMountOptions: current.ossMountOptions.filter(
                    (_, i) => i !== index,
                  ),
                }))
              }
            />
          </div>
          {option.mounts.map((mount, mountIndex) => (
            <OssMountFields
              key={mountIndex}
              mount={mount}
              onChange={(value) =>
                update(index, {
                  ...option,
                  mounts: option.mounts.map((item, i) =>
                    i === mountIndex ? value : item,
                  ),
                })
              }
            />
          ))}
        </div>
      ))}
    </OptionSection>
  );
};

const AgenticFsOptions: React.FC<{
  settings: AgentAdvancedSettings;
  setSettings: React.Dispatch<React.SetStateAction<AgentAdvancedSettings>>;
  vpcId?: string;
}> = ({ settings, setSettings, vpcId }) => {
  const update = (index: number, option: AgenticFsMountOption) =>
    setSettings((current) => ({
      ...current,
      agenticFsMountOptions: current.agenticFsMountOptions.map((item, i) =>
        i === index ? option : item,
      ),
    }));
  return (
    <OptionSection
      title="AgenticFS 挂载"
      onAdd={() =>
        setSettings((current) => ({
          ...current,
          agenticFsMountOptions: [
            ...current.agenticFsMountOptions,
            {
              id: newId(),
              name: "",
              mounts: [
                { server: "", path: "/", mountPath: "", readOnly: false },
              ],
            },
          ],
        }))
      }
    >
      {settings.agenticFsMountOptions.map((option, index) => (
        <div key={option.id} className="rounded-lg border border-gray-200 p-3">
          <div className="flex gap-3">
            <input
              className={`${inputClass} flex-1`}
              value={option.name}
              placeholder="配置名称"
              onChange={(event) =>
                update(index, { ...option, name: event.target.value })
              }
            />
            <DeleteButton
              onClick={() =>
                setSettings((current) => ({
                  ...current,
                  agenticFsMountOptions: current.agenticFsMountOptions.filter(
                    (_, i) => i !== index,
                  ),
                }))
              }
            />
          </div>
          {option.mounts.map((mount, mountIndex) => (
            <AgenticFsMountFields
              key={mountIndex}
              mount={mount}
              vpcId={vpcId}
              onChange={(value) =>
                update(index, {
                  ...option,
                  mounts: option.mounts.map((item, i) =>
                    i === mountIndex ? value : item,
                  ),
                })
              }
            />
          ))}
        </div>
      ))}
    </OptionSection>
  );
};
