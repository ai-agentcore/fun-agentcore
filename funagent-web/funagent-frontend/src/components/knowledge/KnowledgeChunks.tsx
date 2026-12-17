import React, { useCallback, useRef, useState } from "react";
import * as api from "../../api/nativeKnowledgeBases";
import type { ChunkResult } from "../../api/dto/knowledgeBase";
import { chunkWriteMessage } from "../../utils/nativeKnowledgeBase";
import { useKnowledgeCursor } from "../../hooks/useKnowledgeCursor";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import { useAlert } from "../../contexts/AlertContext";
import { errorToModalOptions } from "../../contexts/ErrorModalContext";
import { Button } from "../ui/button";
import { Modal } from "../ui/modal";
import { ResourceListToolbar } from "../ResourceListToolbar";
import { CursorPager, Field, fieldClass, LoadState } from "./KnowledgeUi";

export const KnowledgeChunks = ({
  workspaceId: w,
  knowledgeBaseId: k,
  assetId,
  onClearAsset,
}: {
  workspaceId: string;
  knowledgeBaseId: string;
  assetId?: string;
  onClearAsset: () => void;
}) => {
  const alerts = useAlert();
  const guard = useScopedRequestGuard(`${w}:${k}:${assetId}`);
  const [keyword, setKeyword] = useState("");
  const [enabled, setEnabled] = useState("");
  const [busy, setBusy] = useState(false);
  const [selected, setSelected] = useState<ChunkResult[]>([]);
  const [editing, setEditing] = useState<ChunkResult | null>(null);
  const [content, setContent] = useState("");
  const retry = useRef({ body: "", token: "" });
  const fetchPage = useCallback(
    (nextToken?: string) =>
      api.listChunks(w, k, {
        assetId,
        keyword,
        enabled: enabled === "" ? undefined : enabled === "true",
        maxResults: 20,
        nextToken,
      }),
    [w, k, assetId, keyword, enabled],
  );
  const cursor = useKnowledgeCursor(
    `${w}:${k}:${assetId}:${keyword}:${enabled}`,
    fetchPage,
  );
  const run = async (action: () => Promise<void>) => {
    const valid = guard("action");
    setBusy(true);
    try {
      await action();
    } catch (e) {
      if (valid()) {
        const opts = errorToModalOptions(e);
        if (opts) alerts.showError(opts);
      }
    } finally {
      if (valid()) {
        setSelected([]);
        await cursor.load();
        setBusy(false);
      }
    }
  };
  const changeBatch = (nextEnabled: boolean) =>
    void run(async () => {
      const groups = new Map<string, ChunkResult[]>();
      selected.forEach((item) =>
        groups.set(item.assetId!, [...(groups.get(item.assetId!) ?? []), item]),
      );
      const messages = [];
      for (const [id, rows] of groups) {
        const result = await api.updateChunks(w, k, id, {
          chunks: rows.map((row) => ({
            chunkSeq: row.chunkSeq,
            chunkToken: row.chunkToken,
            enabled: nextEnabled,
          })),
        });
        messages.push(chunkWriteMessage(result));
      }
      alerts.showSuccess(messages[0]);
    });
  const same = (a: ChunkResult, b: ChunkResult) =>
    a.assetId === b.assetId &&
    a.chunkSeq === b.chunkSeq &&
    a.chunkToken === b.chunkToken;
  return (
    <>
      <ResourceListToolbar
        searchValue={keyword}
        onSearchChange={(s) => {
          setKeyword(s);
          setSelected([]);
        }}
        searchPlaceholder="搜索分片正文"
        onRefresh={() => {
          setSelected([]);
          void cursor.load();
        }}
        refreshing={cursor.loading}
      />
      <div className="mb-4 flex flex-wrap items-center gap-3 text-sm">
        <select
          aria-label="分片启用状态"
          className={`${fieldClass} !w-auto`}
          value={enabled}
          onChange={(e) => {
            setEnabled(e.target.value);
            setSelected([]);
          }}
        >
          <option value="">全部分片</option>
          <option value="true">已启用</option>
          <option value="false">已禁用</option>
        </select>
        {assetId && (
          <Button variant="outline" size="sm" onClick={onClearAsset}>
            清除文档筛选
          </Button>
        )}
        <span className="text-gray-500">已选 {selected.length} 项</span>
        <Button
          variant="outline"
          size="sm"
          disabled={!selected.length || busy}
          onClick={() => changeBatch(true)}
        >
          批量启用
        </Button>
        <Button
          variant="outline"
          size="sm"
          disabled={!selected.length || busy}
          onClick={() => changeBatch(false)}
        >
          批量禁用
        </Button>
      </div>
      <LoadState
        loading={cursor.loading}
        error={cursor.error}
        empty={cursor.page.items?.length ? undefined : "暂无匹配的分片"}
      >
        <div className="space-y-3">
          {cursor.page.items?.map((chunk) => (
            <article
              key={`${chunk.assetId}:${chunk.chunkSeq}`}
              className="rounded-xl border border-gray-200 bg-white p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <input
                    type="checkbox"
                    aria-label={`选择分片 ${chunk.chunkSeq}`}
                    disabled={busy}
                    checked={selected.some((row) => same(row, chunk))}
                    onChange={(e) =>
                      setSelected((rows) =>
                        e.target.checked
                          ? [...rows, chunk]
                          : rows.filter((row) => !same(row, chunk)),
                      )
                    }
                  />
                  <span className="text-sm font-medium">
                    #{chunk.chunkSeq} · {chunk.fileName}
                  </span>
                  <span className="text-xs text-gray-400">
                    {chunk.chunkSize} 字符
                  </span>
                </div>
                <div className="flex items-center gap-3">
                  <label className="flex items-center gap-2 text-sm text-gray-600">
                    <input
                      type="checkbox"
                      checked={chunk.enabled !== false}
                      disabled={busy}
                      onChange={(e) =>
                        void run(async () => {
                          const result = await api.updateChunk(
                            w,
                            k,
                            chunk.assetId!,
                            chunk.chunkSeq!,
                            {
                              chunkToken: chunk.chunkToken,
                              enabled: e.target.checked,
                            },
                          );
                          alerts.showSuccess(chunkWriteMessage(result));
                        })
                      }
                    />
                    启用
                  </label>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={busy}
                    onClick={() =>
                      void run(async () => {
                        const result = await api.getChunk(
                          w,
                          k,
                          chunk.assetId!,
                          chunk.chunkSeq!,
                        );
                        setEditing(result);
                        setContent(result.content ?? "");
                        retry.current = { body: "", token: "" };
                      })
                    }
                  >
                    查看／编辑
                  </Button>
                </div>
              </div>
              <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-6 text-gray-600">
                {chunk.content}
              </p>
              {(chunk.titlePath || chunk.sourceLocation) && (
                <p className="mt-3 text-xs text-gray-400">
                  {[chunk.titlePath, chunk.sourceLocation]
                    .filter(Boolean)
                    .join(" · ")}
                </p>
              )}
            </article>
          ))}
        </div>
      </LoadState>
      <CursorPager
        index={cursor.index}
        total={cursor.page.totalCount}
        hasNext={Boolean(cursor.page.nextToken)}
        loading={cursor.loading}
        onPrevious={() => {
          setSelected([]);
          cursor.previous();
        }}
        onNext={() => {
          setSelected([]);
          cursor.next();
        }}
      />
      <Modal
        isOpen={Boolean(editing)}
        onClose={() => {
          if (!busy) setEditing(null);
        }}
        title={`编辑分片 #${editing?.chunkSeq ?? ""}`}
      >
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault();
            void run(async () => {
              const body = { chunkToken: editing!.chunkToken, content };
              const serialized = JSON.stringify({
                assetId: editing!.assetId,
                seq: editing!.chunkSeq,
                body,
              });
              if (retry.current.body !== serialized)
                retry.current = {
                  body: serialized,
                  token: crypto.randomUUID(),
                };
              const result = await api.updateChunk(
                w,
                k,
                editing!.assetId!,
                editing!.chunkSeq!,
                body,
                retry.current.token,
              );
              alerts.showSuccess(chunkWriteMessage(result));
              setEditing(null);
            });
          }}
        >
          <Field
            label="正文"
            hint="修改正文后会重新处理文档；处理完成前保留原发布结果。"
          >
            <textarea
              className={fieldClass}
              rows={12}
              required
              value={content}
              onChange={(e) => setContent(e.target.value)}
            />
          </Field>
          <div className="flex justify-end gap-2">
            <Button
              type="button"
              variant="outline"
              disabled={busy}
              onClick={() => setEditing(null)}
            >
              取消
            </Button>
            <Button
              type="submit"
              disabled={busy || content === editing?.content}
            >
              保存
            </Button>
          </div>
        </form>
      </Modal>
    </>
  );
};
