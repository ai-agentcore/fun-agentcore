import React, { useCallback, useState } from "react";
import { FileText, Pencil, Play, Square, Trash2 } from "lucide-react";
import * as api from "../../api/nativeKnowledgeBases";
import type { KnowledgeBaseSourceResult } from "../../api/dto/knowledgeBase";
import {
  buildKnowledgeSource,
  sourceDraft,
  type KnowledgeSourceDraft,
} from "../../utils/nativeKnowledgeBase";
import { useKnowledgeCursor } from "../../hooks/useKnowledgeCursor";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import { useAlert } from "../../contexts/AlertContext";
import { errorToModalOptions } from "../../contexts/ErrorModalContext";
import { ResourceListToolbar } from "../ResourceListToolbar";
import { Button } from "../ui/button";
import { Modal } from "../ui/modal";
import {
  CursorPager,
  Field,
  fieldClass,
  LoadState,
  Status,
} from "./KnowledgeUi";

export const KnowledgeSources = ({
  workspaceId: w,
  knowledgeBaseId: k,
}: {
  workspaceId: string;
  knowledgeBaseId: string;
}) => {
  const alerts = useAlert();
  const guard = useScopedRequestGuard(`${w}:${k}`);
  const [search, setSearch] = useState("");
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState<{
    mode: "create" | "edit" | "view";
    existing?: KnowledgeBaseSourceResult;
  } | null>(null);
  const fetchPage = useCallback(
    (nextToken?: string) =>
      api.listKnowledgeBaseSources(w, k, {
        namePrefix: search,
        maxResults: 20,
        nextToken,
      }),
    [w, k, search],
  );
  const cursor = useKnowledgeCursor(`${w}:${k}:${search}`, fetchPage);
  const run = async (action: () => Promise<void>) => {
    const valid = guard("mutation");
    setBusy(true);
    try {
      await action();
      if (valid()) await cursor.load();
    } catch (e) {
      if (valid()) {
        const opts = errorToModalOptions(e);
        if (opts) alerts.showError(opts);
      }
    } finally {
      if (valid()) setBusy(false);
    }
  };
  return (
    <>
      <ResourceListToolbar
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="按名称前缀搜索来源"
        onRefresh={() => void cursor.load()}
        refreshing={cursor.loading}
        createAction={{
          label: "添加来源",
          onClick: () => setForm({ mode: "create" }),
        }}
      />
      <p className="mb-4 text-sm text-gray-500">
        从 OSS 或飞书知识空间导入文档。保存来源后，点击“启动”执行导入。
      </p>
      <LoadState
        loading={cursor.loading}
        error={cursor.error}
        empty={cursor.page.items?.length ? undefined : "暂无外部来源"}
      >
        <div className="overflow-x-auto rounded-xl border">
          <table className="w-full text-left text-sm">
            <thead className="bg-gray-50 text-gray-500">
              <tr>
                {["名称", "类型", "来源", "状态", "操作"].map((label) => (
                  <th className="px-4 py-3 font-medium" key={label}>
                    {label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {cursor.page.items?.map((source) => (
                <tr className="bg-white" key={source.eventStreamingName}>
                  <td className="px-4 py-4 font-medium">
                    {source.eventStreamingName}
                    <p className="mt-1 text-xs font-normal text-gray-500">
                      {source.description}
                    </p>
                  </td>
                  <td className="px-4 py-4">
                    {source.source?.sourceOSSParameters ? "OSS" : "飞书"}
                  </td>
                  <td className="max-w-xs break-all px-4 py-4 text-gray-500">
                    {source.source?.sourceOSSParameters
                      ? `${source.source.sourceOSSParameters.bucketName}/${source.source.sourceOSSParameters.prefix ?? ""}`
                      : source.source?.sourceFeiShuDocsParameters
                          ?.knowledgeSpaceName}
                  </td>
                  <td className="px-4 py-4">
                    <Status value={source.status} />
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-1">
                      <Button
                        variant="ghost"
                        size="sm"
                        disabled={busy}
                        onClick={() =>
                          void run(async () => {
                            const existing = await api.getKnowledgeBaseSource(
                              w,
                              k,
                              source.eventStreamingName!,
                            );
                            setForm({ mode: "view", existing });
                          })
                        }
                      >
                        <FileText className="mr-1 h-3.5 w-3.5" />
                        详情
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        disabled={busy || source.status === "RUNNING"}
                        title={
                          source.status === "RUNNING"
                            ? "请先暂停来源"
                            : "编辑来源"
                        }
                        onClick={() =>
                          void run(async () => {
                            const existing = await api.getKnowledgeBaseSource(
                              w,
                              k,
                              source.eventStreamingName!,
                            );
                            setForm({ mode: "edit", existing });
                          })
                        }
                      >
                        <Pencil className="mr-1 h-3.5 w-3.5" />
                        编辑
                      </Button>
                      {source.status === "RUNNING" ? (
                        <Button
                          size="sm"
                          variant="ghost"
                          disabled={busy}
                          onClick={() =>
                            void run(async () => {
                              await api.pauseKnowledgeBaseSource(
                                w,
                                k,
                                source.eventStreamingName!,
                              );
                              alerts.showSuccess("已提交暂停");
                            })
                          }
                        >
                          <Square className="mr-1 h-3.5 w-3.5" />
                          暂停
                        </Button>
                      ) : (
                        <Button
                          size="sm"
                          variant="ghost"
                          disabled={
                            busy ||
                            ![
                              "READY",
                              "PAUSED",
                              "STARTING_FAILED",
                              "RUNNING_FAILED",
                            ].includes(source.status ?? "")
                          }
                          onClick={() =>
                            void run(async () => {
                              await api.startKnowledgeBaseSource(
                                w,
                                k,
                                source.eventStreamingName!,
                              );
                              alerts.showSuccess("已提交启动");
                            })
                          }
                        >
                          <Play className="mr-1 h-3.5 w-3.5" />
                          启动
                        </Button>
                      )}
                      <Button
                        size="sm"
                        variant="ghost"
                        className="text-red-600 hover:text-red-700"
                        disabled={busy}
                        onClick={() =>
                          alerts.showConfirm({
                            title: "删除外部来源",
                            message: `确定删除「${source.eventStreamingName}」吗？已导入的知识库文档会保留。`,
                            type: "danger",
                            onCancel: alerts.closeConfirm,
                            onConfirm: () =>
                              run(async () => {
                                alerts.updateConfirmState({
                                  confirmLoading: true,
                                });
                                try {
                                  await api.deleteKnowledgeBaseSource(
                                    w,
                                    k,
                                    source.eventStreamingName!,
                                  );
                                  alerts.closeConfirm();
                                  alerts.showSuccess("来源已删除");
                                } catch (e) {
                                  alerts.closeConfirm();
                                  throw e;
                                }
                              }),
                          })
                        }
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
      {form && (
        <SourceForm
          key={`${form.mode}:${form.existing?.eventStreamingName}`}
          mode={form.mode}
          existing={form.existing}
          busy={busy}
          onClose={() => {
            if (!busy) setForm(null);
          }}
          onSubmit={(draft) =>
            void run(async () => {
              const body = buildKnowledgeSource(draft, form.existing);
              if (form.mode === "edit") {
                const { eventStreamingName, ...update } = body;
                await api.updateKnowledgeBaseSource(
                  w,
                  k,
                  form.existing!.eventStreamingName!,
                  update,
                );
              } else await api.createKnowledgeBaseSource(w, k, body);
              setForm(null);
              alerts.showSuccess("来源已保存，请点击启动执行导入");
            })
          }
        />
      )}
    </>
  );
};

const SourceForm = ({
  mode,
  existing,
  busy,
  onClose,
  onSubmit,
}: {
  mode: "create" | "edit" | "view";
  existing?: KnowledgeBaseSourceResult;
  busy: boolean;
  onClose: () => void;
  onSubmit: (draft: KnowledgeSourceDraft) => void;
}) => {
  const [draft, setDraft] = useState(() => sourceDraft(existing));
  const view = mode === "view";
  const input = (
    key: keyof KnowledgeSourceDraft,
    label: string,
    options: { required?: boolean; type?: string; hint?: string } = {},
  ) => (
    <Field label={label} hint={options.hint}>
      <input
        className={fieldClass}
        value={draft[key]}
        disabled={view || busy}
        required={options.required}
        type={options.type ?? "text"}
        onChange={(e) => setDraft({ ...draft, [key]: e.target.value })}
      />
    </Field>
  );
  return (
    <Modal
      isOpen
      onClose={onClose}
      title={view ? "来源详情" : mode === "edit" ? "编辑来源" : "添加来源"}
    >
      <form
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          onSubmit(draft);
        }}
      >
        <Field label="来源名称">
          <input
            className={fieldClass}
            disabled={mode !== "create" || busy}
            required
            pattern="[a-zA-Z0-9_-]+"
            minLength={2}
            maxLength={127}
            value={draft.name}
            onChange={(e) => setDraft({ ...draft, name: e.target.value })}
          />
        </Field>
        <Field label="来源类型">
          <select
            className={fieldClass}
            disabled={mode !== "create" || busy}
            value={draft.type}
            onChange={(e) =>
              setDraft({ ...draft, type: e.target.value as "OSS" | "FEISHU" })
            }
          >
            <option value="OSS">OSS</option>
            <option value="FEISHU">飞书知识空间</option>
          </select>
        </Field>
        {input("description", "描述")}
        {draft.type === "OSS" ? (
          <>
            {input("bucketName", "Bucket 名称", { required: true })}
            {input("prefix", "文件前缀", {
              hint: "留空表示 Bucket 内的所有文件",
            })}
            {input("fileExtensions", "文件后缀筛选", {
              hint: "可选，多个后缀用逗号分隔",
            })}
          </>
        ) : (
          <>
            {input("appId", "应用 App ID", { required: true })}
            {!view &&
              input("appSecret", "应用 App Secret", {
                type: "password",
                required: mode === "create",
                hint: mode === "edit" ? "留空沿用已保存的密钥" : undefined,
              })}
            {input("knowledgeSpaceName", "知识空间名称", { required: true })}
          </>
        )}
        {view && (
          <div className="flex items-center justify-between text-sm">
            <span className="text-gray-500">状态</span>
            <Status value={existing?.status} />
          </div>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <Button
            type="button"
            variant="outline"
            disabled={busy}
            onClick={onClose}
          >
            {view ? "关闭" : "取消"}
          </Button>
          {!view && (
            <Button type="submit" disabled={busy}>
              {busy ? "保存中..." : "保存来源"}
            </Button>
          )}
        </div>
      </form>
    </Modal>
  );
};
