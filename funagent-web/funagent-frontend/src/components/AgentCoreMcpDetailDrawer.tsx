import React, { useCallback, useEffect, useState } from "react";
import { Pencil, RefreshCw, Trash2, Wrench, X } from "lucide-react";
import {
  getAgentCoreMcpServer,
  listAgentCoreMcpTools,
  type AgentCoreMcpDetail,
  type AgentCoreMcpServer,
  type AgentCoreMcpTool,
} from "../api/agentCoreTools";
import { Button } from "./ui/button";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";

interface AgentCoreMcpDetailDrawerProps {
  isOpen: boolean;
  workspaceId: string;
  server: AgentCoreMcpServer | null;
  resourceLabel?: "工具" | "知识库";
  onClose: () => void;
  onEdit?: (serverId: string) => void;
  onDelete?: (server: AgentCoreMcpServer) => void;
}

function formatDate(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

function schemaParameters(schema?: string): string[] {
  if (!schema) return [];
  try {
    const parsed = JSON.parse(schema) as {
      properties?: Record<string, unknown>;
    };
    return Object.keys(parsed.properties ?? {});
  } catch {
    return [];
  }
}

export const AgentCoreMcpDetailDrawer: React.FC<
  AgentCoreMcpDetailDrawerProps
> = ({
  isOpen,
  workspaceId,
  server,
  resourceLabel = "工具",
  onClose,
  onEdit,
  onDelete,
}) => {
  const [detail, setDetail] = useState<AgentCoreMcpDetail | null>(null);
  const [tools, setTools] = useState<AgentCoreMcpTool[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [toolsError, setToolsError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(
    `${isOpen}:${workspaceId}:${server?.mcpServerId ?? ""}`,
  );

  const load = useCallback(async () => {
    if (!server?.mcpServerId) return;
    const isCurrent = beginRequest("detail");
    setLoading(true);
    setError(null);
    setToolsError(null);
    setTools([]);
    try {
      const mcp = await getAgentCoreMcpServer(workspaceId, server.mcpServerId);
      if (!isCurrent()) return;
      setDetail(mcp);
      if (mcp.status === "READY") {
        try {
          const toolItems = await listAgentCoreMcpTools(
            workspaceId,
            server.mcpServerId,
          );
          if (isCurrent()) setTools(toolItems);
        } catch (reason) {
          if (isCurrent())
            setToolsError(
              reason instanceof Error ? reason.message : "加载工具列表失败",
            );
        }
      }
    } catch (reason) {
      if (isCurrent()) {
        setError(reason instanceof Error ? reason.message : "加载工具详情失败");
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, server, workspaceId]);

  useEffect(() => {
    if (!isOpen || !server) return;
    setDetail(null);
    setTools([]);
    void load();
  }, [isOpen, load, server]);

  if (!isOpen || !server) return null;
  const shown = detail ?? server;
  const addresses = [
    ...new Set(
      [
        detail?.endpoint,
        ...(detail?.addresses ?? []),
        server.endpoint,
        ...(server.addresses ?? []),
      ].filter((value): value is string => Boolean(value)),
    ),
  ];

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
              {resourceLabel} · {shown.status || "—"}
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
              正在加载{resourceLabel}详情...
            </div>
          ) : error ? (
            <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <p>{error}</p>
              <Button
                variant="outline"
                size="sm"
                className="mt-3"
                onClick={() => void load()}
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
                  <div>
                    <dt className="text-xs text-gray-500">
                      {resourceLabel} ID
                    </dt>
                    <dd className="mt-1 break-all font-mono text-sm text-gray-900">
                      {shown.mcpServerId}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">接入方式</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {shown.type || "—"}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">协议</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {shown.protocol || "—"}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">创建时间</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {formatDate(shown.createdAt)}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">更新时间</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {formatDate(shown.updatedAt)}
                    </dd>
                  </div>
                </dl>
                {shown.statusReason && (
                  <p className="mt-3 text-sm text-gray-600">
                    {shown.statusReason}
                  </p>
                )}
              </section>

              <section>
                <h3 className="mb-2 text-sm font-semibold text-gray-900">
                  描述
                </h3>
                <p className="whitespace-pre-wrap text-sm leading-6 text-gray-700">
                  {shown.description?.trim() || "暂无描述"}
                </p>
              </section>

              <section>
                <h3 className="mb-2 text-sm font-semibold text-gray-900">
                  服务地址
                </h3>
                {addresses.length > 0 ? (
                  <div className="space-y-2">
                    {addresses.map((address) => (
                      <p
                        key={address}
                        className="break-all rounded-lg bg-gray-50 px-3 py-2 font-mono text-xs text-gray-700"
                      >
                        {address}
                      </p>
                    ))}
                  </div>
                ) : (
                  <p className="text-sm text-gray-500">暂无服务地址</p>
                )}
              </section>

              <section>
                <div className="mb-3 flex items-center justify-between">
                  <h3 className="text-sm font-semibold text-gray-900">
                    包含的工具
                  </h3>
                  <span className="text-xs text-gray-500">
                    共 {tools.length} 个
                  </span>
                </div>
                {tools.length === 0 ? (
                  <p className="rounded-xl border border-dashed border-gray-200 py-8 text-center text-sm text-gray-500">
                    {toolsError ??
                      (shown.status === "READY"
                        ? "当前没有可用工具"
                        : "服务尚未就绪，就绪后可查看工具")}
                  </p>
                ) : (
                  <div className="space-y-3">
                    {tools.map((tool, index) => {
                      const parameters = schemaParameters(tool.inputSchema);
                      return (
                        <div
                          key={`${tool.toolName ?? "tool"}:${index}`}
                          className="rounded-xl border border-gray-100 p-4"
                        >
                          <div className="flex items-start gap-3">
                            <div className="rounded-lg bg-indigo-50 p-2 text-indigo-600">
                              <Wrench className="h-4 w-4" />
                            </div>
                            <div className="min-w-0 flex-1">
                              <h4 className="break-all text-sm font-semibold text-gray-900">
                                {tool.toolName || "未命名工具"}
                              </h4>
                              <p className="mt-1 text-sm leading-5 text-gray-600">
                                {tool.toolDescription?.trim() || "暂无描述"}
                              </p>
                              <p className="mt-2 text-xs text-gray-500">
                                {parameters.length > 0
                                  ? `参数：${parameters.join("、")}`
                                  : tool.inputSchema
                                    ? "已配置输入参数"
                                    : "无输入参数"}
                              </p>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
                <Button
                  variant="outline"
                  size="sm"
                  className="mt-3"
                  onClick={() => void load()}
                >
                  刷新详情
                </Button>
              </section>
            </div>
          )}
        </div>

        <div className="flex justify-end gap-2 border-t px-6 py-4">
          {onEdit && (
            <Button
              type="button"
              variant="outline"
              onClick={() => shown.mcpServerId && onEdit(shown.mcpServerId)}
            >
              <Pencil className="mr-1.5 h-4 w-4" />
              编辑
            </Button>
          )}
          {onDelete && (
            <Button
              type="button"
              variant="outline"
              className="text-red-600 hover:text-red-700"
              onClick={() => onDelete(server)}
            >
              <Trash2 className="mr-1.5 h-4 w-4" />
              删除
            </Button>
          )}
          <Button type="button" variant="outline" onClick={onClose}>
            关闭
          </Button>
        </div>
      </aside>
    </>
  );
};
