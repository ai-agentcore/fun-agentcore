import React, { useCallback, useEffect, useRef, useState } from "react";
import { Download, FileText, Trash2, Upload } from "lucide-react";
import * as api from "../../api/nativeKnowledgeBases";
import { ApiError } from "../../api/client";
import type {
  AssetResult,
  KnowledgeBaseResult,
} from "../../api/dto/knowledgeBase";
import { useKnowledgeCursor } from "../../hooks/useKnowledgeCursor";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import { useAlert } from "../../contexts/AlertContext";
import { errorToModalOptions } from "../../contexts/ErrorModalContext";
import { Button } from "../ui/button";
import { Modal } from "../ui/modal";
import { ResourceListToolbar } from "../ResourceListToolbar";
import {
  CursorPager,
  dateText,
  Field,
  fieldClass,
  LastError,
  LoadState,
  Status,
} from "./KnowledgeUi";

interface Props {
  workspaceId: string;
  knowledgeBase: KnowledgeBaseResult;
  onChunks: (assetId: string) => void;
}
export const KnowledgeDocuments = ({
  workspaceId: w,
  knowledgeBase: kb,
  onChunks,
}: Props) => {
  const k = kb.knowledgeBaseId!;
  const alerts = useAlert();
  const guard = useScopedRequestGuard(`${w}:${k}`);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [busy, setBusy] = useState(false);
  const [selected, setSelected] = useState<AssetResult | null>(null);
  const [uploadOpen, setUploadOpen] = useState(false);
  const [replacement, setReplacement] = useState<AssetResult | null>(null);
  const [files, setFiles] = useState<File[]>([]);
  const [metadata, setMetadata] = useState<Record<string, string>>({});
  const [progress, setProgress] = useState<Record<string, string>>({});
  const uploads = useRef(new Map<File, { body: string; token: string }>());
  const abort = useRef(new AbortController());
  useEffect(() => {
    const controller = new AbortController();
    abort.current = controller;
    return () => controller.abort();
  }, []);
  const fetchPage = useCallback(
    (nextToken?: string) =>
      api.listAssets(w, k, {
        maxResults: 20,
        nextToken,
        fileNamePrefix: search,
        status,
      }),
    [w, k, search, status],
  );
  const cursor = useKnowledgeCursor(`${w}:${k}:${search}:${status}`, fetchPage);
  const processing = (cursor.page.items ?? []).some((item) =>
    ["PENDING", "PROCESSING", "DELETING"].includes(item.status ?? ""),
  );
  useEffect(() => {
    if (!processing || cursor.loading) return;
    const timer = setTimeout(() => void cursor.load(), 4000);
    return () => clearTimeout(timer);
  }, [processing, cursor.loading, cursor.load]);
  const report = (e: unknown) => {
    const opts = errorToModalOptions(e);
    if (opts) alerts.showError(opts);
  };
  const run = async (action: () => Promise<unknown>) => {
    const valid = guard("mutation");
    setBusy(true);
    try {
      await action();
      if (valid()) await cursor.load();
    } catch (e) {
      if (valid()) report(e);
    } finally {
      if (valid()) setBusy(false);
    }
  };
  const remove = (asset: AssetResult) =>
    alerts.showConfirm({
      title: "删除文档",
      message: `确定删除「${asset.name ?? asset.fileName}」及其分片吗？此操作不可恢复。`,
      type: "danger",
      onCancel: alerts.closeConfirm,
      onConfirm: () =>
        run(async () => {
          alerts.updateConfirmState({ confirmLoading: true });
          try {
            const result = await api.deleteAsset(w, k, asset.assetId!);
            if (result.status === "FAILED")
              throw new ApiError(result.lastError?.message ?? result.status, {
                code: result.lastError?.code,
              });
            alerts.closeConfirm();
            alerts.showSuccess(
              result.status === "DELETED" ? "文档已删除" : "文档删除处理中",
            );
          } catch (e) {
            alerts.closeConfirm();
            throw e;
          }
        }),
    });
  const startUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!files.length) return;
    const valid = guard("upload");
    setBusy(true);
    try {
      for (const [index, file] of files.entries()) {
        const key = String(index);
        if (!valid()) return;
        if (["PENDING", "PROCESSING", "COMPLETED"].includes(progress[key]))
          continue;
        const signature = JSON.stringify(metadata);
        if (uploads.current.get(file)?.body !== signature)
          uploads.current.set(file, {
            body: signature,
            token: crypto.randomUUID(),
          });
        setProgress((p) => ({ ...p, [key]: "上传中..." }));
        try {
          const result = await api.uploadKnowledgeFile(
            w,
            k,
            file,
            uploads.current.get(file)!.token,
            {
              ...(replacement
                ? { assetId: replacement.assetId, overwrite: true }
                : {}),
              metadata: Object.entries(metadata).map(([key, value]) => ({
                key,
                value,
              })),
            },
            abort.current.signal,
          );
          if (!valid()) return;
          setProgress((p) => ({ ...p, [key]: result.status! }));
          if (result.status === "FAILED")
            throw new ApiError(result.lastError?.message ?? result.status, {
              code: result.lastError?.code,
            });
        } catch (e) {
          if (valid())
            setProgress((p) => ({ ...p, [key]: (e as Error).message }));
          throw e;
        }
      }
      if (valid()) {
        alerts.showSuccess("文件上传已提交，请查看文档处理状态");
        await cursor.load();
      }
    } catch (e) {
      if (valid()) report(e);
    } finally {
      if (valid()) setBusy(false);
    }
  };
  const metadataFields = (kb.metadataSchema ?? []).filter(
    (item) => item.valueMode === "CONSTANT" && !item.value,
  );
  return (
    <>
      <ResourceListToolbar
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="按文件名前缀搜索文档"
        onRefresh={() => void cursor.load()}
        refreshing={cursor.loading}
        createAction={{
          label: "上传文件",
          onClick: () => {
            setReplacement(null);
            setFiles([]);
            setProgress({});
            setMetadata({});
            uploads.current.clear();
            setUploadOpen(true);
          },
        }}
      />
      <div className="mb-4 flex items-center gap-3 text-sm text-gray-500">
        <span>处理状态</span>
        <select
          aria-label="文档处理状态"
          className={`${fieldClass} !w-auto`}
          value={status}
          onChange={(e) => setStatus(e.target.value)}
        >
          <option value="">全部</option>
          {[
            "UPLOADING",
            "PENDING",
            "PROCESSING",
            "COMPLETED",
            "FAILED",
            "DELETING",
          ].map((s) => (
            <option key={s} value={s}>
              {
                {
                  UPLOADING: "待上传",
                  PENDING: "待处理",
                  PROCESSING: "处理中",
                  COMPLETED: "已完成",
                  FAILED: "失败",
                  DELETING: "删除中",
                }[s]
              }
            </option>
          ))}
        </select>
      </div>
      <LoadState
        loading={cursor.loading}
        error={cursor.error}
        empty={
          cursor.page.items?.length
            ? undefined
            : "暂无文档，请上传文件或添加外部来源"
        }
      >
        <div className="overflow-x-auto rounded-xl border border-gray-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-gray-50 text-gray-500">
              <tr>
                {[
                  "文档名称",
                  "处理状态",
                  "分片数",
                  "更新时间",
                  "启用",
                  "操作",
                ].map((label) => (
                  <th className="px-4 py-3 font-medium" key={label}>
                    {label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {cursor.page.items?.map((asset) => (
                <tr key={asset.assetId} className="bg-white align-top">
                  <td className="max-w-xs px-4 py-4">
                    <p
                      className="truncate font-medium"
                      title={asset.name ?? asset.fileName}
                    >
                      {asset.name ?? asset.fileName}
                    </p>
                    <p className="mt-1 truncate text-xs text-gray-400">
                      {asset.sourceType ?? "文件上传"} ·{" "}
                      {asset.sizeBytes !== undefined
                        ? `${(asset.sizeBytes / 1024).toFixed(1)} KB`
                        : "—"}
                    </p>
                    <LastError value={asset.lastError} />
                    {asset.publishedResultAvailable &&
                      asset.status !== "COMPLETED" && (
                        <p className="mt-1 text-xs text-emerald-600">
                          已发布版本仍可检索
                        </p>
                      )}
                  </td>
                  <td className="px-4 py-4">
                    <Status value={asset.status} />
                  </td>
                  <td className="px-4 py-4">{asset.chunkCount ?? "—"}</td>
                  <td className="whitespace-nowrap px-4 py-4 text-xs text-gray-500">
                    {dateText(asset.updatedAt)}
                  </td>
                  <td className="px-4 py-4">
                    <input
                      aria-label={`启用 ${asset.name ?? asset.fileName}`}
                      type="checkbox"
                      checked={asset.enabled !== false}
                      disabled={busy}
                      onChange={(e) =>
                        void run(() =>
                          api.updateAsset(w, k, asset.assetId!, {
                            enabled: e.target.checked,
                          }),
                        )
                      }
                    />
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-1">
                      <Button
                        size="sm"
                        variant="ghost"
                        disabled={busy}
                        onClick={() =>
                          void run(async () =>
                            setSelected(
                              await api.getAsset(w, k, asset.assetId!),
                            ),
                          )
                        }
                      >
                        <FileText className="mr-1 h-3.5 w-3.5" />
                        详情
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => onChunks(asset.assetId!)}
                      >
                        分片
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        disabled={!asset.publishedResultAvailable || busy}
                        onClick={() =>
                          void run(async () => {
                            const result = await api.getAssetDownloadUrl(
                              w,
                              k,
                              asset.assetId!,
                            );
                            window.open(
                              result.downloadUrl!,
                              "_blank",
                              "noopener,noreferrer",
                            );
                          })
                        }
                      >
                        <Download className="mr-1 h-3.5 w-3.5" />
                        下载
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        disabled={
                          busy ||
                          ["PENDING", "PROCESSING", "DELETING"].includes(
                            asset.status ?? "",
                          )
                        }
                        onClick={() => {
                          setReplacement(asset);
                          setFiles([]);
                          setProgress({});
                          uploads.current.clear();
                          const editable = new Set(
                            metadataFields.map((m) => m.name),
                          );
                          setMetadata(
                            Object.fromEntries(
                              (asset.metadata ?? [])
                                .filter((m) => editable.has(m.key))
                                .map((m) => [m.key!, m.value ?? ""]),
                            ),
                          );
                          setUploadOpen(true);
                        }}
                      >
                        <Upload className="mr-1 h-3.5 w-3.5" />
                        重新上传
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        className="text-red-600 hover:text-red-700"
                        disabled={busy || asset.status === "DELETING"}
                        onClick={() => remove(asset)}
                      >
                        <Trash2 className="mr-1 h-3.5 w-3.5" />
                        删除
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </LoadState>
      <CursorPager
        index={cursor.index}
        total={cursor.page.totalCount}
        hasNext={Boolean(cursor.page.nextToken)}
        loading={cursor.loading}
        onPrevious={cursor.previous}
        onNext={cursor.next}
      />
      <Modal
        isOpen={uploadOpen}
        onClose={() => {
          if (!busy) setUploadOpen(false);
        }}
        title={replacement ? "重新上传文档" : "上传文件"}
      >
        <form className="space-y-4" onSubmit={startUpload}>
          <p className="text-sm text-gray-500">
            文件上传完成后自动解析并生成分片。
          </p>
          <input
            aria-label="选择文档"
            type="file"
            multiple={!replacement}
            disabled={busy}
            onChange={(e) => {
              setFiles(Array.from(e.target.files ?? []));
              setProgress({});
              uploads.current.clear();
            }}
            className={fieldClass}
          />
          {metadataFields.map((m) => (
            <Field key={m.name} label={m.name!}>
              <input
                className={fieldClass}
                maxLength={1024}
                disabled={busy}
                value={metadata[m.name!] ?? ""}
                onChange={(e) =>
                  setMetadata({ ...metadata, [m.name!]: e.target.value })
                }
              />
            </Field>
          ))}
          <div className="max-h-48 space-y-2 overflow-y-auto">
            {files.map((f, i) => (
              <div key={i} className="flex justify-between gap-2 text-xs">
                <span className="truncate">{f.name}</span>
                <span className="shrink-0">
                  {progress[String(i)] ? (
                    <Status value={progress[String(i)]} />
                  ) : (
                    "待上传"
                  )}
                </span>
              </div>
            ))}
          </div>
          <div className="flex justify-end gap-2">
            <Button
              type="button"
              variant="outline"
              disabled={busy}
              onClick={() => setUploadOpen(false)}
            >
              关闭
            </Button>
            <Button type="submit" disabled={!files.length || busy}>
              <Upload className="mr-1 h-4 w-4" />
              {busy ? "上传中..." : "开始上传"}
            </Button>
          </div>
        </form>
      </Modal>
      {selected && (
        <AssetDetails
          asset={selected}
          busy={busy}
          onClose={() => setSelected(null)}
          onSave={(patch) =>
            void run(async () => {
              const next = await api.updateAsset(
                w,
                k,
                selected.assetId!,
                patch,
              );
              setSelected(next);
              alerts.showSuccess("文档信息已更新");
            })
          }
        />
      )}
    </>
  );
};

const AssetDetails = ({
  asset,
  busy,
  onClose,
  onSave,
}: {
  asset: AssetResult;
  busy: boolean;
  onClose: () => void;
  onSave: (v: {
    name: string;
    metadata: Array<{ key?: string; value?: string }>;
  }) => void;
}) => {
  const [name, setName] = useState(asset.name ?? asset.fileName ?? "");
  return (
    <Modal isOpen onClose={onClose} title="文档详情">
      <div className="space-y-4">
        <Field label="文档名称">
          <input
            className={fieldClass}
            maxLength={255}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </Field>
        <dl className="grid grid-cols-[80px_1fr] gap-3 text-sm">
          <dt className="text-gray-500">文件名</dt>
          <dd className="break-all">{asset.fileName}</dd>
          <dt className="text-gray-500">状态</dt>
          <dd>
            <Status value={asset.status} />
          </dd>
          <dt className="text-gray-500">分片数</dt>
          <dd>{asset.chunkCount ?? "—"}</dd>
          <dt className="text-gray-500">来源</dt>
          <dd className="break-all">
            {asset.sourceUri ?? asset.sourceType ?? "文件上传"}
          </dd>
          <dt className="text-gray-500">更新时间</dt>
          <dd>{dateText(asset.updatedAt)}</dd>
        </dl>
        <LastError value={asset.lastError} />
        {Boolean(asset.metadata?.length) && (
          <div className="space-y-2 border-t pt-3">
            <h4 className="text-sm font-medium">元数据</h4>
            {asset.metadata?.map((m) => (
              <div key={m.key} className="flex gap-3 text-sm">
                <span className="text-gray-500">{m.key}</span>
                <span className="break-all">{m.value || "—"}</span>
              </div>
            ))}
          </div>
        )}
        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={onClose}>
            关闭
          </Button>
          <Button
            disabled={busy || !name.trim()}
            onClick={() => onSave({ name: name.trim(), metadata: [] })}
          >
            保存
          </Button>
        </div>
      </div>
    </Modal>
  );
};
