import React, { useCallback, useEffect, useState } from "react";
import { Power, RefreshCw, Server, Trash2, Wrench } from "lucide-react";
import { startAgentCoreMemoryMcp } from "../api/agentCoreMemories";
import {
  deleteAgentCoreMcpServer,
  listAgentCoreMcpServers,
  listAgentCoreMcpTools,
  type AgentCoreMcpServer,
  type AgentCoreMcpTool,
} from "../api/agentCoreTools";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { Button } from "./ui/button";

interface MemoryMcpPanelProps {
  workspaceId: string;
  memoryStoreName: string;
  storeReady: boolean;
}

function newClientToken(): string | undefined {
  return typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : undefined;
}

function statusClass(status?: string): string {
  if (status === "READY") return "bg-emerald-50 text-emerald-700";
  if (status === "FAILED") return "bg-red-50 text-red-700";
  if (status === "CREATING" || status === "UPDATING") {
    return "bg-amber-50 text-amber-700";
  }
  return "bg-gray-100 text-gray-600";
}

function isTransitioning(status?: string): boolean {
  return (
    status === "CREATING" || status === "UPDATING" || status === "DELETING"
  );
}

export const MemoryMcpPanel: React.FC<MemoryMcpPanelProps> = ({
  workspaceId,
  memoryStoreName,
  storeReady,
}) => {
  const { showConfirm, closeConfirm, showError, showSuccess } = useAlert();
  const [server, setServer] = useState<AgentCoreMcpServer | null>(null);
  const [tools, setTools] = useState<AgentCoreMcpTool[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const beginRequest = useScopedRequestGuard(
    `${workspaceId}:${memoryStoreName}:memory-mcp`,
  );

  const load = useCallback(async () => {
    const isCurrent = beginRequest("memory-mcp");
    setLoading(true);
    setError(null);
    try {
      const servers = await listAgentCoreMcpServers(workspaceId, {
        officialTag: "MEMORY",
        customTag: memoryStoreName,
        usageActive: true,
      });
      const associated = servers.filter(
        (item) =>
          item.officialTag === "MEMORY" &&
          item.customTags?.includes(memoryStoreName),
      );
      if (associated.length > 1) {
        throw new Error(
          "当前记忆空间关联了多个 MCP Server，请先在工具管理中处理",
        );
      }
      const nextServer = associated[0] ?? null;
      const nextTools =
        nextServer?.status === "READY" && nextServer.mcpServerId
          ? await listAgentCoreMcpTools(workspaceId, nextServer.mcpServerId)
          : [];
      if (isCurrent()) {
        setServer(nextServer);
        setTools(nextTools);
      }
    } catch (reason) {
      if (isCurrent()) {
        setServer(null);
        setTools([]);
        setError(
          reason instanceof Error ? reason.message : "加载记忆 MCP 失败",
        );
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, memoryStoreName, workspaceId]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!isTransitioning(server?.status)) return;
    const timer = window.setInterval(() => void load(), 3000);
    return () => window.clearInterval(timer);
  }, [load, server?.status]);

  const start = async () => {
    const isCurrent = beginRequest("start-memory-mcp");
    setSubmitting(true);
    try {
      await startAgentCoreMemoryMcp(
        workspaceId,
        memoryStoreName,
        newClientToken(),
      );
      if (isCurrent()) {
        showSuccess("记忆 MCP 已开始部署");
        await load();
      }
    } catch (reason) {
      if (isCurrent()) {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      }
    } finally {
      if (isCurrent()) setSubmitting(false);
    }
  };

  const requestStop = () => {
    if (!server?.mcpServerId) return;
    const target = server;
    const isCurrent = beginRequest("stop-memory-mcp");
    showConfirm({
      title: "关闭记忆 MCP",
      message:
        "关闭后，已绑定该 MCP 的 Agent 将无法继续通过它读写当前记忆空间。",
      confirmText: "关闭",
      cancelText: "取消",
      type: "danger",
      onConfirm: async () => {
        closeConfirm();
        if (!isCurrent() || !target.mcpServerId) return;
        setSubmitting(true);
        try {
          await deleteAgentCoreMcpServer(workspaceId, target.mcpServerId);
          if (isCurrent()) {
            showSuccess("记忆 MCP 已关闭");
            await load();
          }
        } catch (reason) {
          if (isCurrent()) {
            const options = errorToModalOptions(reason);
            if (options) showError(options);
          }
        } finally {
          if (isCurrent()) setSubmitting(false);
        }
      },
      onCancel: closeConfirm,
    });
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center gap-2 py-24 text-sm text-gray-500">
        <RefreshCw className="h-4 w-4 animate-spin" /> 正在加载 MCP 服务...
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center gap-3 py-20">
        <p className="text-sm text-red-600">{error}</p>
        <Button variant="outline" onClick={() => void load()}>
          重试
        </Button>
      </div>
    );
  }

  if (!server) {
    return (
      <section className="flex min-h-[420px] flex-col items-center justify-center rounded-2xl border border-gray-200 bg-gray-50/40 px-6 text-center">
        <div className="mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-indigo-50 text-indigo-600">
          <Server className="h-8 w-8" />
        </div>
        <h2 className="text-lg font-semibold text-gray-900">
          记忆 MCP 服务未启动
        </h2>
        <p className="mt-2 max-w-xl text-sm leading-6 text-gray-500">
          启动后，平台会部署一个与当前记忆空间关联的 MCP Server。Agent
          绑定该工具后，即可通过 MCP 工具读写和检索长期记忆。
        </p>
        <Button
          className="mt-6 bg-gray-900 text-white hover:bg-gray-800"
          disabled={!storeReady || submitting}
          onClick={() => void start()}
        >
          {submitting ? (
            <RefreshCw className="mr-1.5 h-4 w-4 animate-spin" />
          ) : (
            <Power className="mr-1.5 h-4 w-4" />
          )}
          启动 MCP 服务
        </Button>
        {!storeReady && (
          <p className="mt-3 text-xs text-amber-600">
            记忆空间就绪后才可以启动 MCP 服务。
          </p>
        )}
      </section>
    );
  }

  return (
    <section className="overflow-hidden rounded-2xl border border-gray-200 bg-white">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-gray-100 px-5 py-4">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="font-semibold text-gray-900">
              {server.name || memoryStoreName}
            </h2>
            <span
              className={`rounded-full px-2 py-0.5 text-xs font-medium ${statusClass(server.status)}`}
            >
              {server.status || "UNKNOWN"}
            </span>
          </div>
          <p className="mt-1 text-xs text-gray-500">
            与记忆空间 {memoryStoreName} 关联
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            disabled={submitting}
            onClick={() => void load()}
          >
            <RefreshCw className="mr-1.5 h-4 w-4" /> 刷新
          </Button>
          <Button
            variant="outline"
            size="sm"
            className="text-red-600 hover:bg-red-50 hover:text-red-700"
            disabled={submitting || isTransitioning(server.status)}
            onClick={requestStop}
          >
            <Trash2 className="mr-1.5 h-4 w-4" /> 关闭服务
          </Button>
        </div>
      </div>

      <div className="space-y-5 p-5">
        {server.statusReason && server.status === "FAILED" && (
          <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            {server.statusReason}
          </div>
        )}
        <dl className="grid grid-cols-1 gap-4 text-sm sm:grid-cols-2">
          <div>
            <dt className="text-xs text-gray-500">MCP Server ID</dt>
            <dd className="mt-1 break-all font-mono text-xs text-gray-900">
              {server.mcpServerId}
            </dd>
          </div>
          <div>
            <dt className="text-xs text-gray-500">服务地址</dt>
            <dd className="mt-1 break-all text-xs text-gray-900">
              {server.endpoint || server.addresses?.[0] || "服务部署完成后生成"}
            </dd>
          </div>
        </dl>

        <div>
          <div className="mb-3 flex items-center gap-2">
            <Wrench className="h-4 w-4 text-indigo-600" />
            <h3 className="text-sm font-semibold text-gray-900">MCP 工具</h3>
          </div>
          {server.status !== "READY" ? (
            <div className="rounded-xl bg-gray-50 px-4 py-8 text-center text-sm text-gray-500">
              MCP 服务正在准备中，部署完成后将显示可用工具。
            </div>
          ) : tools.length === 0 ? (
            <div className="rounded-xl bg-gray-50 px-4 py-8 text-center text-sm text-gray-500">
              当前 MCP Server 没有返回工具定义。
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
              {tools.map((tool, index) => (
                <article
                  key={tool.toolName || index}
                  className="rounded-xl border border-gray-200 p-4"
                >
                  <p className="font-mono text-sm font-medium text-gray-900">
                    {tool.toolName || "未命名工具"}
                  </p>
                  <p className="mt-2 text-xs leading-5 text-gray-500">
                    {tool.toolDescription || "暂无描述"}
                  </p>
                </article>
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
};
