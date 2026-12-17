import React, { useCallback, useEffect, useState } from "react";
import { RefreshCw } from "lucide-react";
import {
  listAdvancedAgenticFsAccessPoints,
  listAdvancedAgenticFsFileSystems,
  listAdvancedOssBuckets,
  listAdvancedSlsLogstores,
  listAdvancedSlsProjects,
  type AgentSlsLoggingOption,
  type AgentOssMountPoint,
  type AgenticFsMountPoint,
} from "../../services/agentAdvancedSettings";

const inputClass =
  "h-9 w-full rounded-md border border-gray-300 bg-white px-3 text-sm outline-none focus:border-blue-400 disabled:bg-gray-50";

type Loader<T> = (() => Promise<T[]>) | null;

function useResourceList<T>(load: Loader<T>) {
  const [revision, setRevision] = useState(0);
  const [state, setState] = useState<{
    source: Loader<T>;
    items: T[];
    loading: boolean;
    error: string | null;
  }>({ source: null, items: [], loading: false, error: null });

  useEffect(() => {
    let active = true;
    setState({ source: load, items: [], loading: Boolean(load), error: null });
    if (load) {
      load().then(
        (items) => {
          if (active)
            setState({ source: load, items, loading: false, error: null });
        },
        (reason: unknown) => {
          if (active)
            setState({
              source: load,
              items: [],
              loading: false,
              error: reason instanceof Error ? reason.message : "加载资源失败",
            });
        },
      );
    }
    return () => {
      active = false;
    };
  }, [load, revision]);

  // A parent selection may change before its effect runs. Never expose the old parent's options.
  const current =
    state.source === load
      ? state
      : { items: [] as T[], loading: Boolean(load), error: null };
  return { ...current, refresh: () => setRevision((value) => value + 1) };
}

interface Choice {
  value: string;
  label: string;
  disabled?: boolean;
  reason?: string;
}

function ResourceSelect({
  label,
  value,
  choices,
  loading,
  error,
  disabled,
  hint,
  onChange,
  onRefresh,
}: {
  label: string;
  value: string;
  choices: Choice[];
  loading: boolean;
  error: string | null;
  disabled?: boolean;
  hint?: string;
  onChange: (value: string) => void;
  onRefresh: () => void;
}) {
  const selected = choices.find((choice) => choice.value === value);
  return (
    <div className="min-w-0">
      <div className="mb-2 flex items-center justify-between gap-2">
        <span className="text-sm text-gray-700">{label}</span>
        <button
          type="button"
          onClick={onRefresh}
          disabled={disabled || loading}
          className="rounded p-1 text-gray-500 hover:bg-gray-100 disabled:opacity-40"
          aria-label={`刷新${label}`}
          title={`刷新${label}`}
        >
          <RefreshCw
            className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`}
          />
        </button>
      </div>
      <select
        aria-label={label}
        className={inputClass}
        value={value}
        disabled={disabled || loading}
        onChange={(event) => onChange(event.target.value)}
      >
        <option value="" disabled>
          {disabled
            ? hint || `请先选择上级资源`
            : loading
              ? "加载中..."
              : error
                ? "加载失败，请刷新"
                : choices.length
                  ? `请选择${label}`
                  : `暂无可用${label}`}
        </option>
        {value && !selected && (
          <option value={value} disabled>
            {value}（当前配置）
          </option>
        )}
        {choices.map((choice) => (
          <option
            key={choice.value}
            value={choice.value}
            disabled={choice.disabled}
          >
            {choice.label}
            {choice.reason ? `（${choice.reason}）` : ""}
          </option>
        ))}
      </select>
      {error && (
        <p role="alert" className="mt-1 text-xs text-red-600">
          {error}
        </p>
      )}
      {hint && disabled && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
      {selected?.reason && (
        <p className="mt-1 text-xs text-amber-700">{selected.reason}</p>
      )}
      {value && !selected && !loading && !disabled && !error && (
        <p className="mt-1 text-xs text-amber-700">
          当前配置未在资源目录中找到，原值已保留。
        </p>
      )}
    </div>
  );
}

export function SlsLoggingFields({
  option,
  onChange,
}: {
  option: AgentSlsLoggingOption;
  onChange: (patch: Partial<AgentSlsLoggingOption>) => void;
}) {
  const projects = useResourceList(listAdvancedSlsProjects);
  const loadLogstores = useCallback(
    () => listAdvancedSlsLogstores(option.project),
    [option.project],
  );
  const logstores = useResourceList(option.project ? loadLogstores : null);
  return (
    <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
      <ResourceSelect
        label="SLS Project"
        value={option.project}
        choices={projects.items.map((item) => ({
          value: item.projectName,
          label: item.projectName,
        }))}
        {...projects}
        onRefresh={projects.refresh}
        onChange={(project) => onChange({ project, logstore: "" })}
      />
      <ResourceSelect
        label="Logstore"
        value={option.logstore}
        choices={logstores.items.map((name) => ({ value: name, label: name }))}
        {...logstores}
        onRefresh={logstores.refresh}
        disabled={!option.project}
        hint="请先选择 SLS Project"
        onChange={(logstore) => onChange({ logstore })}
      />
    </div>
  );
}

export function OssMountFields({
  mount,
  onChange,
}: {
  mount: AgentOssMountPoint;
  onChange: (mount: AgentOssMountPoint) => void;
}) {
  const buckets = useResourceList(listAdvancedOssBuckets);
  return (
    <div className="mt-3 grid grid-cols-1 gap-3 md:grid-cols-3">
      <ResourceSelect
        label="OSS Bucket"
        value={mount.bucketName}
        choices={buckets.items.map((name) => ({ value: name, label: name }))}
        {...buckets}
        onRefresh={buckets.refresh}
        onChange={(bucketName) => onChange({ ...mount, bucketName })}
      />
      <PathField
        label="Bucket 目录"
        value={mount.path}
        onChange={(path) => onChange({ ...mount, path })}
      />
      <PathField
        label="挂载路径"
        value={mount.mountPath}
        onChange={(mountPath) => onChange({ ...mount, mountPath })}
      />
      <ReadOnlyField
        checked={mount.readOnly}
        onChange={(readOnly) => onChange({ ...mount, readOnly })}
      />
    </div>
  );
}

export function AgenticFsMountFields({
  mount,
  vpcId,
  onChange,
}: {
  mount: AgenticFsMountPoint;
  vpcId?: string;
  onChange: (mount: AgenticFsMountPoint) => void;
}) {
  const fileSystems = useResourceList(listAdvancedAgenticFsFileSystems);
  const [fileSystemId, setFileSystemId] = useState("");
  const [resolving, setResolving] = useState(false);
  const [resolveError, setResolveError] = useState<string | null>(null);
  const [restoreRevision, setRestoreRevision] = useState(0);
  const loadAccessPoints = useCallback(
    () => listAdvancedAgenticFsAccessPoints(fileSystemId, vpcId!),
    [fileSystemId, vpcId],
  );
  const accessPoints = useResourceList(
    fileSystemId && vpcId ? loadAccessPoints : null,
  );

  // Saved settings contain only the domain. Recover the resource identity without changing the saved DTO.
  useEffect(() => {
    let active = true;
    setResolveError(null);
    setResolving(false);
    if (
      fileSystemId ||
      !mount.server ||
      !vpcId ||
      fileSystems.loading ||
      fileSystems.error
    )
      return;
    setResolving(true);
    void (async () => {
      const errors: string[] = [];
      for (const fs of fileSystems.items) {
        try {
          const points = await listAdvancedAgenticFsAccessPoints(
            fs.fileSystemId,
            vpcId,
          );
          if (!active) return;
          if (points.some((point) => point.domainName === mount.server)) {
            setFileSystemId(fs.fileSystemId);
            setResolving(false);
            return;
          }
        } catch (reason) {
          if (!active) return;
          errors.push(
            reason instanceof Error ? reason.message : "查询接入点失败",
          );
        }
      }
      if (active) {
        setResolving(false);
        setResolveError(
          errors[0] ||
            "当前服务地址未在接入点目录中找到，原值已保留。可重新选择文件系统和接入点。",
        );
      }
    })();
    return () => {
      active = false;
    };
  }, [
    fileSystemId,
    mount.server,
    vpcId,
    fileSystems.items,
    fileSystems.loading,
    fileSystems.error,
    restoreRevision,
  ]);

  return (
    <div className="mt-3 space-y-3">
      {!vpcId && (
        <p className="text-xs text-amber-700">
          当前工作空间未绑定 VPC，无法选择 AgenticFS 接入点。
        </p>
      )}
      {resolving && (
        <p className="text-xs text-gray-500">正在匹配已有接入点...</p>
      )}
      {resolveError && (
        <p role="alert" className="text-xs text-amber-700">
          {resolveError}
          <button
            type="button"
            className="ml-2 underline"
            onClick={() => setRestoreRevision((value) => value + 1)}
          >
            重试
          </button>
        </p>
      )}
      <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
        <ResourceSelect
          label="AgenticFS 文件系统"
          value={fileSystemId}
          choices={fileSystems.items.map((fs) => ({
            value: fs.fileSystemId,
            label: fs.description
              ? `${fs.description} · ${fs.fileSystemId}`
              : fs.fileSystemId,
          }))}
          {...fileSystems}
          onRefresh={fileSystems.refresh}
          disabled={!vpcId}
          onChange={(id) => {
            setFileSystemId(id);
            onChange({ ...mount, server: "" });
          }}
        />
        <ResourceSelect
          label="接入点"
          value={mount.server}
          choices={accessPoints.items.map((point) => ({
            value: point.domainName,
            label: point.accessPointName || point.accessPointId,
            disabled: !point.selectable,
            reason: point.unavailableReason,
          }))}
          {...accessPoints}
          onRefresh={accessPoints.refresh}
          disabled={!fileSystemId || !vpcId}
          hint="请先选择文件系统"
          onChange={(server) => onChange({ ...mount, server })}
        />
      </div>
      <label className="block text-sm text-gray-700">
        服务地址
        <input
          className={`${inputClass} mt-2 bg-gray-50`}
          aria-label="AgenticFS 服务地址"
          value={mount.server}
          readOnly
          placeholder="选择接入点后自动填入"
        />
      </label>
      <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
        <PathField
          label="服务端目录"
          value={mount.path}
          onChange={(path) => onChange({ ...mount, path })}
        />
        <PathField
          label="挂载路径"
          value={mount.mountPath}
          onChange={(mountPath) => onChange({ ...mount, mountPath })}
        />
      </div>
      <ReadOnlyField
        checked={mount.readOnly}
        onChange={(readOnly) => onChange({ ...mount, readOnly })}
      />
    </div>
  );
}

function PathField({
  label,
  value,
  onChange,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <label className="block text-sm text-gray-700">
      {label}
      <input
        className={`${inputClass} mt-2`}
        aria-label={label}
        value={value}
        placeholder="/"
        onChange={(event) => onChange(event.target.value)}
      />
    </label>
  );
}

function ReadOnlyField({
  checked,
  onChange,
}: {
  checked: boolean;
  onChange: (checked: boolean) => void;
}) {
  return (
    <label className="flex items-center gap-2 text-sm text-gray-700">
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
      />
      只读
    </label>
  );
}
