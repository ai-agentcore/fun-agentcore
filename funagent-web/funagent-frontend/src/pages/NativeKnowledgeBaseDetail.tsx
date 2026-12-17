import React, { useCallback, useEffect, useState } from "react";
import { ArrowLeft, Pencil, RotateCw } from "lucide-react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { getKnowledgeBase } from "../api/nativeKnowledgeBases";
import type { KnowledgeBaseResult } from "../api/dto/knowledgeBase";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { Button } from "../components/ui/button";
import {
  dateText,
  LastError,
  LoadState,
  Status,
} from "../components/knowledge/KnowledgeUi";
import { KnowledgeDocuments } from "../components/knowledge/KnowledgeDocuments";
import { KnowledgeChunks } from "../components/knowledge/KnowledgeChunks";
import { KnowledgeSources } from "../components/knowledge/KnowledgeSources";
import { KnowledgeRetrieval } from "../components/knowledge/KnowledgeRetrieval";

export const NativeKnowledgeBaseDetail: React.FC = () => {
  const { currentWorkspaceId } = useWorkspace();
  const { knowledgeBaseId } = useParams();
  return (
    <KnowledgeBaseDetail
      key={`${currentWorkspaceId}:${knowledgeBaseId}`}
      workspaceId={currentWorkspaceId}
      id={knowledgeBaseId!}
    />
  );
};
const KnowledgeBaseDetail = ({
  workspaceId: w,
  id,
}: {
  workspaceId: string | null;
  id: string;
}) => {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const tab = params.get("tab") ?? "documents";
  const guard = useScopedRequestGuard(`${w}:${id}`);
  const [data, setData] = useState<KnowledgeBaseResult | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const load = useCallback(async () => {
    if (!w) {
      setLoading(false);
      return;
    }
    const valid = guard();
    setLoading(true);
    setError(null);
    try {
      const result = await getKnowledgeBase(w, id);
      if (valid()) setData(result);
    } catch (e) {
      if (valid()) {
        setError((e as Error).message);
        setData(null);
      }
    } finally {
      if (valid()) setLoading(false);
    }
  }, [w, id, guard]);
  useEffect(() => {
    void load();
  }, [load]);
  useEffect(() => {
    if (data?.status !== "Creating" || loading) return;
    const timer = setTimeout(() => void load(), 4000);
    return () => clearTimeout(timer);
  }, [data?.status, loading, load]);
  const onChunks = (assetId: string) => setParams({ tab: "chunks", assetId });
  return (
    <div className="flex h-full flex-col bg-gray-50">
      <header className="shrink-0 border-b bg-white px-6 py-4">
        <div className="flex items-center justify-between gap-4">
          <div className="flex min-w-0 items-center gap-3">
            <Button
              variant="ghost"
              size="icon"
              aria-label="返回知识库"
              onClick={() => navigate("/knowledge-bases")}
            >
              <ArrowLeft className="h-5 w-5" />
            </Button>
            <h1 className="truncate text-xl font-semibold">
              {data?.name ?? "知识库详情"}
            </h1>
            {data && <Status value={data.status} />}
          </div>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="sm"
              disabled={loading || !w}
              onClick={() => void load()}
            >
              <RotateCw
                className={`mr-1.5 h-4 w-4 ${loading ? "animate-spin" : ""}`}
              />
              刷新
            </Button>
            <Button
              variant="outline"
              size="sm"
              disabled={data?.status !== "Active"}
              onClick={() =>
                navigate(
                  `/knowledge-bases/native/${encodeURIComponent(id)}/edit`,
                )
              }
            >
              <Pencil className="mr-1.5 h-4 w-4" />
              编辑
            </Button>
          </div>
        </div>
        {data && (
          <div className="ml-12 mt-3 space-y-2">
            <p className="text-sm text-gray-500">
              {data.description || "暂无描述"}
            </p>
            <p className="text-xs text-gray-400">
              {data.embeddingModel} · {data.embeddingDimension} 维 · 更新于{" "}
              {dateText(data.updatedAt)}
            </p>
            <LastError value={data.lastError} />
          </div>
        )}
      </header>
      <main className="min-h-0 flex-1 overflow-y-auto p-6">
        <LoadState
          loading={loading}
          error={error}
          empty={!w ? "请先选择工作空间" : undefined}
        >
          {data?.status === "Active" ? (
            <div className="rounded-2xl border bg-white p-5">
              <div
                role="tablist"
                aria-label="知识库详情"
                className="mb-5 flex gap-6 overflow-x-auto border-b"
              >
                {[
                  { id: "documents", label: "文档" },
                  { id: "chunks", label: "分片" },
                  { id: "sources", label: "外部来源" },
                  { id: "retrieval", label: "召回测试" },
                ].map((t) => (
                  <button
                    key={t.id}
                    role="tab"
                    aria-selected={tab === t.id}
                    onClick={() => setParams({ tab: t.id })}
                    className={`shrink-0 border-b-2 pb-3 text-sm font-medium ${tab === t.id ? "border-gray-900 text-gray-900" : "border-transparent text-gray-500"}`}
                  >
                    {t.label}
                  </button>
                ))}
              </div>
              {tab === "documents" && (
                <KnowledgeDocuments
                  workspaceId={w!}
                  knowledgeBase={data}
                  onChunks={onChunks}
                />
              )}
              {tab === "chunks" && (
                <KnowledgeChunks
                  key={params.get("assetId") ?? "all"}
                  workspaceId={w!}
                  knowledgeBaseId={id}
                  assetId={params.get("assetId") ?? undefined}
                  onClearAsset={() => setParams({ tab: "chunks" })}
                />
              )}
              {tab === "sources" && (
                <KnowledgeSources workspaceId={w!} knowledgeBaseId={id} />
              )}
              {tab === "retrieval" && (
                <KnowledgeRetrieval
                  workspaceId={w!}
                  knowledgeBase={data}
                  onChunks={onChunks}
                />
              )}
            </div>
          ) : (
            data && (
              <div className="py-20 text-center text-sm text-gray-500">
                {data.status === "Creating"
                  ? "知识库正在创建，完成后即可上传文档和配置来源。"
                  : "当前状态暂不能管理文档，请查看知识库状态及错误信息。"}
              </div>
            )
          )}
        </LoadState>
      </main>
    </div>
  );
};
