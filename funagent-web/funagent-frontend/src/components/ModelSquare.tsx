import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Copy, RefreshCw } from "lucide-react";
import {
  listAgentCoreModelConnections,
  type AgentCoreModelConnection,
} from "../api/agentCoreModels";
import { Card } from "./ui/card";
import { Button } from "./ui/button";
import { DetailDrawer } from "./DetailDrawer";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";

const DEFAULT_PAGE_SIZE = 12;
const PAGE_SIZE_OPTIONS = [12, 15, 20] as const;

function formatCreatedLabel(createdAt?: string): string | null {
  if (!createdAt?.trim()) return null;
  const date = new Date(createdAt);
  if (Number.isNaN(date.getTime())) return createdAt;
  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

export interface ModelSquareProps {
  searchKeyword: string;
  workspaceId?: string | null;
  onTotalChange?: (total: number) => void;
  onLoadingChange?: (loading: boolean) => void;
  refreshKey?: number;
}

export const ModelSquare: React.FC<ModelSquareProps> = ({
  searchKeyword,
  workspaceId,
  onTotalChange,
  onLoadingChange,
  refreshKey,
}) => {
  const [connections, setConnections] = useState<AgentCoreModelConnection[]>(
    [],
  );
  const [loading, setLoading] = useState(Boolean(workspaceId));
  const [error, setError] = useState<string | null>(null);
  const [pageNumber, setPageNumber] = useState(1);
  const [pageSize, setPageSize] = useState<number>(DEFAULT_PAGE_SIZE);
  const [selectedConnection, setSelectedConnection] =
    useState<AgentCoreModelConnection | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const fetchList = useCallback(async () => {
    const isCurrent = beginRequest("model-connections");
    if (!workspaceId) {
      setConnections([]);
      setSelectedConnection(null);
      setDetailOpen(false);
      setLoading(false);
      return;
    }
    setConnections([]);
    setSelectedConnection(null);
    setDetailOpen(false);
    setLoading(true);
    setError(null);
    try {
      const nextConnections = await listAgentCoreModelConnections(workspaceId);
      if (isCurrent()) setConnections(nextConnections);
    } catch (reason) {
      if (isCurrent()) {
        setError(
          reason instanceof Error
            ? reason.message
            : "加载模型连接失败，请重试",
        );
        setConnections([]);
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, workspaceId]);

  useEffect(() => {
    void fetchList();
  }, [fetchList, refreshKey]);

  useEffect(() => {
    onLoadingChange?.(loading);
  }, [loading, onLoadingChange]);

  const filteredConnections = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return connections;
    return connections.filter((connection) => {
      return [
        connection.name,
        connection.description,
        connection.connectionId,
        connection.providerType,
        connection.protocol,
        connection.endpoint,
        ...(connection.models ?? []).flatMap((model) => [
          model.modelName,
          model.modelId,
        ]),
      ].some((value) => value?.toLowerCase().includes(keyword));
    });
  }, [connections, searchKeyword]);

  useEffect(() => {
    setPageNumber(1);
  }, [pageSize, searchKeyword, workspaceId]);

  useEffect(() => {
    onTotalChange?.(filteredConnections.length);
  }, [filteredConnections.length, onTotalChange]);

  const totalPages = Math.max(
    1,
    Math.ceil(filteredConnections.length / pageSize),
  );
  const currentPage = Math.min(pageNumber, totalPages);
  const pageConnections = filteredConnections.slice(
    (currentPage - 1) * pageSize,
    currentPage * pageSize,
  );

  const openDetail = (connection: AgentCoreModelConnection) => {
    setSelectedConnection(connection);
    setDetailOpen(true);
  };

  return (
    <>
      <div className="flex h-full flex-col">
        <div className="mb-4 flex items-center gap-3">
          <div className="text-sm text-gray-500">
            {workspaceId ? "当前工作空间" : "请先选择工作空间"}
          </div>
        </div>

        <div className="flex-1 overflow-y-auto">
          {loading && (
            <div className="flex flex-col items-center justify-center py-20">
              <RefreshCw className="mb-3 h-10 w-10 animate-spin text-gray-400" />
              <span className="text-sm text-gray-500">加载中...</span>
            </div>
          )}

          {!loading && error && (
            <div className="flex flex-col items-center justify-center py-20">
              <p className="mb-3 text-red-600">{error}</p>
              <Button variant="outline" onClick={() => void fetchList()}>
                重试
              </Button>
            </div>
          )}

          {!loading && !error && !workspaceId && (
            <div className="py-16 text-center text-sm text-gray-500">
              请先在顶部选择一个工作空间，再查看模型连接。
            </div>
          )}

          {!loading &&
            !error &&
            workspaceId &&
            pageConnections.length === 0 && (
              <div className="flex flex-col items-center justify-center py-16 text-center">
                <p className="text-sm text-gray-500">
                  {searchKeyword.trim()
                    ? "暂无匹配的模型连接"
                    : "当前工作空间暂无模型连接"}
                </p>
              </div>
            )}

          {!loading && !error && pageConnections.length > 0 && (
            <>
              <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
                {pageConnections.map((connection) => {
                  const modelCount = connection.models?.length ?? 0;
                  return (
                    <Card
                      key={connection.connectionId}
                      className="group relative rounded-2xl border border-gray-200/80 bg-white p-5 transition-all hover:border-indigo-300/60 hover:shadow-md"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="min-w-0">
                          <h3
                            className="truncate text-xl font-bold tracking-tight text-gray-900"
                            title={connection.name}
                          >
                            {connection.name}
                          </h3>
                          <p
                            className="mt-1 truncate text-xs text-gray-500"
                            title={connection.connectionId}
                          >
                            {connection.connectionId}
                          </p>
                        </div>
                        {connection.status && (
                          <span
                            className={`shrink-0 rounded-full px-2 py-1 text-xs font-medium ${connection.status.toLowerCase() === "active" ? "bg-emerald-50 text-emerald-700" : "bg-gray-100 text-gray-600"}`}
                          >
                            {connection.status}
                          </span>
                        )}
                      </div>

                      <div className="mt-4 rounded-xl border border-sky-100 bg-sky-50/70 p-4">
                        <p className="text-sm font-medium text-gray-900">
                          {[connection.providerType, connection.protocol]
                            .filter(Boolean)
                            .join(" · ") || "模型连接"}
                        </p>
                        <p className="mt-1 text-xs text-gray-500">
                          {modelCount > 0
                            ? `包含 ${modelCount} 个模型`
                            : "暂未返回模型目录"}
                        </p>
                        <div className="mt-3 flex items-center gap-2 border-t border-sky-100 pt-3">
                          <p
                            className="min-w-0 flex-1 truncate text-xs text-gray-600"
                            title={connection.endpoint}
                          >
                            {connection.endpoint ?? "Endpoint 不可见"}
                          </p>
                          <button
                            type="button"
                            className="rounded-md p-1.5 text-gray-500 hover:bg-white hover:text-gray-900 disabled:opacity-40"
                            disabled={!connection.endpoint}
                            aria-label="复制 Endpoint"
                            onClick={() => {
                              if (connection.endpoint)
                                void navigator.clipboard.writeText(
                                  connection.endpoint,
                                );
                            }}
                          >
                            <Copy className="h-4 w-4" />
                          </button>
                        </div>
                      </div>

                      <div className="mt-4 flex flex-wrap gap-2 text-xs text-gray-600">
                        {connection.credentialConfigured != null && (
                          <span className="rounded-md bg-gray-100 px-2 py-1">
                            {connection.credentialConfigured
                              ? "凭证已配置"
                              : "凭证未配置"}
                          </span>
                        )}
                        {connection.apiKeyCount != null && (
                          <span className="rounded-md bg-gray-100 px-2 py-1">
                            API Key {connection.apiKeyCount}
                          </span>
                        )}
                        {(connection.models ?? []).slice(0, 2).map((model) => (
                          <span
                            key={model.modelId ?? model.modelName}
                            className="rounded-md bg-indigo-50 px-2 py-1 text-indigo-700"
                          >
                            {model.modelName ?? model.modelId}
                          </span>
                        ))}
                        {modelCount > 2 && (
                          <span className="rounded-md bg-indigo-50 px-2 py-1 text-indigo-700">
                            +{modelCount - 2}
                          </span>
                        )}
                      </div>

                      <p className="mt-4 line-clamp-2 min-h-10 text-sm leading-relaxed text-gray-500">
                        {connection.description?.trim() || "暂无描述"}
                      </p>

                      <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
                        <span className="text-xs text-gray-400">
                          {formatCreatedLabel(connection.createdAt) ?? ""}
                        </span>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => openDetail(connection)}
                        >
                          详情
                        </Button>
                      </div>
                    </Card>
                  );
                })}
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                <div className="text-sm text-gray-500">
                  共 {filteredConnections.length} 个模型连接
                </div>
                <div className="flex items-center gap-2 text-sm text-gray-500">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={currentPage <= 1}
                    onClick={() => setPageNumber((page) => page - 1)}
                  >
                    上一页
                  </Button>
                  <span>
                    {currentPage} / {totalPages}
                  </span>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={currentPage >= totalPages}
                    onClick={() => setPageNumber((page) => page + 1)}
                  >
                    下一页
                  </Button>
                  <select
                    className="h-9 rounded-md border border-gray-200 bg-white px-2"
                    value={pageSize}
                    onChange={(event) =>
                      setPageSize(Number(event.target.value))
                    }
                  >
                    {PAGE_SIZE_OPTIONS.map((size) => (
                      <option key={size} value={size}>
                        每页 {size}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </>
          )}
        </div>
      </div>

      {selectedConnection && (
        <DetailDrawer
          isOpen={detailOpen}
          onClose={() => setDetailOpen(false)}
          title={selectedConnection.name}
          description={selectedConnection.description ?? ""}
          category={
            [selectedConnection.providerType, selectedConnection.protocol]
              .filter(Boolean)
              .join(" · ") || "模型连接"
          }
          type="modelConnection"
          modelInfoConfigs={selectedConnection.models ?? []}
          onPrimaryAction={() => setDetailOpen(false)}
          primaryActionLabel="关闭"
        />
      )}
    </>
  );
};
