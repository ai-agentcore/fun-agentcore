import React, { useState } from "react";
import { Search } from "lucide-react";
import { searchKnowledgeBase } from "../../api/nativeKnowledgeBases";
import { buildKnowledgeSearch } from "../../utils/nativeKnowledgeBase";
import type {
  KnowledgeBaseResult,
  SearchKnowledgeBaseResult,
} from "../../api/dto/knowledgeBase";
import { useWorkspace } from "../../contexts/WorkspaceContext";
import { useAlert } from "../../contexts/AlertContext";
import { errorToModalOptions } from "../../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import {
  SearchConfigurationFields,
  defaultSearch,
} from "./KnowledgeConfiguration";
import { Field, fieldClass } from "./KnowledgeUi";
import { Button } from "../ui/button";

export const KnowledgeRetrieval = ({
  workspaceId,
  knowledgeBase,
  onChunks,
}: {
  workspaceId: string;
  knowledgeBase: KnowledgeBaseResult;
  onChunks: (assetId: string) => void;
}) => {
  const alerts = useAlert();
  const { workspaces } = useWorkspace();
  const guard = useScopedRequestGuard(
    `${workspaceId}:${knowledgeBase.knowledgeBaseId}`,
  );
  const regionId = workspaces.find((w) => w.id === workspaceId)?.regionId;
  const [query, setQuery] = useState("");
  const [configuration, setConfiguration] = useState({
    ...defaultSearch,
    ...knowledgeBase.searchConfiguration,
  });
  const [result, setResult] = useState<SearchKnowledgeBaseResult | null>(null);
  const [busy, setBusy] = useState(false);
  const [filterKey, setFilterKey] = useState("");
  const [filterValue, setFilterValue] = useState("");
  const field = knowledgeBase.metadataSchema?.find((m) => m.name === filterKey);
  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const valid = guard();
    setBusy(true);
    setResult(null);
    try {
      let metadataFilter: string | undefined;
      if (field) {
        const value =
          field.type === "LONG" || field.type === "DOUBLE"
            ? Number(filterValue)
            : field.type === "BOOLEAN"
              ? filterValue === "true"
              : filterValue;
        metadataFilter = JSON.stringify({
          AndAll: [{ Key: filterKey, Operator: "Equals", Value: value }],
        });
      }
      const next = await searchKnowledgeBase(
        workspaceId,
        knowledgeBase.knowledgeBaseId!,
        buildKnowledgeSearch(query, configuration, metadataFilter),
      );
      if (valid()) setResult(next);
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
    <div className="grid items-start gap-6 lg:grid-cols-[minmax(280px,380px)_1fr]">
      <form
        onSubmit={submit}
        className="space-y-5 rounded-xl border bg-gray-50/60 p-5"
      >
        <div>
          <h2 className="font-semibold">召回测试</h2>
          <p className="mt-1 text-xs text-gray-500">
            测试已发布文档的检索效果，本次调整不会修改知识库配置。
          </p>
        </div>
        <Field label="查询内容">
          <textarea
            className={fieldClass}
            required
            maxLength={4096}
            rows={4}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="输入要检索的问题"
          />
        </Field>
        <SearchConfigurationFields
          value={configuration}
          onChange={(v) => setConfiguration({ ...defaultSearch, ...v })}
          regionId={regionId}
        />
        {Boolean(knowledgeBase.metadataSchema?.length) && (
          <>
            <Field label="元数据筛选（等于）">
              <select
                className={fieldClass}
                value={filterKey}
                onChange={(e) => {
                  setFilterKey(e.target.value);
                  setFilterValue("");
                }}
              >
                <option value="">不筛选</option>
                {knowledgeBase.metadataSchema?.map((m) => (
                  <option key={m.name} value={m.name}>
                    {m.name}
                  </option>
                ))}
              </select>
            </Field>
            {field && (
              <Field label="筛选值">
                {field.type === "BOOLEAN" ? (
                  <select
                    className={fieldClass}
                    required
                    value={filterValue}
                    onChange={(e) => setFilterValue(e.target.value)}
                  >
                    <option value="">请选择</option>
                    <option value="true">true</option>
                    <option value="false">false</option>
                  </select>
                ) : (
                  <input
                    className={fieldClass}
                    required
                    type={
                      field.type === "LONG" || field.type === "DOUBLE"
                        ? "number"
                        : "text"
                    }
                    step={field.type === "LONG" ? 1 : "any"}
                    value={filterValue}
                    onChange={(e) => setFilterValue(e.target.value)}
                  />
                )}
              </Field>
            )}
          </>
        )}
        <Button
          className="w-full"
          type="submit"
          disabled={busy || !query.trim()}
        >
          <Search className="mr-2 h-4 w-4" />
          {busy ? "检索中..." : "开始测试"}
        </Button>
      </form>
      <section className="min-w-0">
        <h2 className="mb-4 font-semibold">
          召回结果
          {result && (
            <span className="ml-3 text-xs font-normal text-gray-500">
              {result.chunks?.length ?? 0} 条 · {result.timeSpent} ms ·{" "}
              {result.scoreType}
            </span>
          )}
        </h2>
        {!result && (
          <p className="py-20 text-center text-sm text-gray-400">
            输入查询内容，开始召回测试
          </p>
        )}
        {result && !result.chunks?.length && (
          <p className="py-20 text-center text-sm text-gray-500">
            没有匹配的已发布分片
          </p>
        )}
        <div className="space-y-4">
          {result?.chunks?.map((chunk, i) => (
            <article
              key={`${chunk.assetId}:${chunk.chunkSeq}`}
              className="rounded-xl border bg-white p-5"
            >
              <div className="flex flex-wrap justify-between gap-2">
                <span className="text-sm font-medium">
                  {i + 1}. {chunk.assetName ?? chunk.fileName} · #
                  {chunk.chunkSeq}
                </span>
                <span className="rounded-md bg-emerald-50 px-2 py-1 text-xs text-emerald-700">
                  得分 {chunk.score}
                </span>
              </div>
              <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-6 text-gray-600">
                {chunk.content}
              </p>
              <div className="mt-4 flex flex-wrap items-center justify-between gap-2 text-xs text-gray-400">
                <span>
                  {[chunk.titlePath, chunk.sourceLocation]
                    .filter(Boolean)
                    .join(" · ")}
                </span>
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => onChunks(chunk.assetId!)}
                >
                  查看文档分片
                </Button>
              </div>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
};
