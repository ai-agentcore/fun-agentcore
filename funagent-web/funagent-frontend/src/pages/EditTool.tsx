import React, { useEffect, useMemo, useState } from "react";
import { ArrowLeft, RefreshCw } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import {
  getAgentCoreMcpServer,
  updateAgentCoreMcpServer,
  type AgentCoreMcpDetail,
} from "../api/agentCoreTools";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";
import {
  buildMcpUpdateBody,
  hasMcpUpstream,
  isEditableMcpType,
  mcpSwaggerError,
} from "../utils/mcpEdit";

function newClientToken(): string | undefined {
  return typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : undefined;
}

export const EditTool: React.FC = () => {
  const navigate = useNavigate();
  const { mcpServerId = "" } = useParams();
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  const { showError, showSuccess } = useAlert();
  const [detail, setDetail] = useState<AgentCoreMcpDetail | null>(null);
  const [description, setDescription] = useState("");
  const [address, setAddress] = useState("");
  const [swaggerConfig, setSwaggerConfig] = useState("");
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setDetail(null);
    setDescription("");
    setAddress("");
    setSwaggerConfig("");
    if (!workspaceId || !mcpServerId) {
      setLoading(false);
      return;
    }
    let active = true;
    setLoading(true);
    getAgentCoreMcpServer(workspaceId, mcpServerId)
      .then((result) => {
        if (!active) return;
        setDetail(result);
        setDescription(result.description ?? "");
        setAddress(result.addresses?.[0] ?? "");
        setSwaggerConfig(result.swaggerConfig ?? "");
      })
      .catch((reason: unknown) => {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [mcpServerId, showError, workspaceId]);

  const swaggerError = useMemo(() => {
    return mcpSwaggerError(detail?.type, swaggerConfig);
  }, [detail?.type, swaggerConfig]);

  const submit = async () => {
    if (!workspaceId || !detail?.mcpServerId) return;
    setSubmitting(true);
    try {
      const body = buildMcpUpdateBody(detail.type, {
        description,
        address,
        swaggerConfig,
      });
      await updateAgentCoreMcpServer(
        workspaceId,
        detail.mcpServerId,
        body,
        newClientToken(),
      );
      showSuccess("工具更新成功");
      navigate("/tools");
    } catch (reason) {
      const options = errorToModalOptions(reason);
      if (options) showError(options);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex h-[calc(100vh-3.5rem)] flex-col bg-gray-50">
      <header className="border-b border-gray-200 bg-white px-6 py-4">
        <div className="flex items-center gap-4">
          <button
            type="button"
            onClick={() => navigate("/tools")}
            className="rounded-lg p-2 hover:bg-gray-50"
            aria-label="返回"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div>
            <h1 className="text-xl font-semibold text-gray-900">编辑工具</h1>
            <p className="mt-1 text-sm text-gray-500">
              {detail?.type === "CODE_PACKAGE"
                ? "修改工具描述"
                : "修改工具描述和上游服务配置"}
            </p>
          </div>
        </div>
      </header>

      <main className="min-h-0 flex-1 overflow-y-auto p-6 md:p-8">
        {loading ? (
          <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
            <RefreshCw className="h-4 w-4 animate-spin" />
            正在加载工具配置...
          </div>
        ) : !detail ? (
          <div className="py-20 text-center text-sm text-gray-500">
            未找到工具详情
          </div>
        ) : (
          <div className="mx-auto max-w-3xl rounded-2xl border border-gray-200 bg-white p-7 shadow-sm">
            <div className="space-y-6">
              {!isEditableMcpType(detail.type) && (
                <p
                  role="alert"
                  className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800"
                >
                  暂不支持编辑该工具的接入方式。
                </p>
              )}
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  工具名称
                </label>
                <Input value={detail.name ?? ""} disabled />
                <p className="mt-1.5 text-xs text-gray-500">
                  工具名称和接入方式创建后不可修改。
                </p>
              </div>
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  描述
                </label>
                <textarea
                  value={description}
                  onChange={(event) => setDescription(event.target.value)}
                  maxLength={1024}
                  className="min-h-24 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
                />
              </div>
              {hasMcpUpstream(detail.type) && (
                <div>
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    {detail.type === "HTTP_TO_MCP"
                      ? "HTTP 服务地址"
                      : "MCP 服务地址"}
                  </label>
                  <Input
                    value={address}
                    onChange={(event) => setAddress(event.target.value)}
                  />
                </div>
              )}
              {detail.type === "HTTP_TO_MCP" && (
                <div>
                  <label className="mb-2 block text-sm font-medium text-gray-900">
                    OpenAPI 文档
                  </label>
                  <textarea
                    value={swaggerConfig}
                    onChange={(event) => setSwaggerConfig(event.target.value)}
                    spellCheck={false}
                    className={`min-h-64 w-full resize-y rounded-lg border p-3 font-mono text-xs outline-none focus:ring-2 ${
                      swaggerError
                        ? "border-red-300 focus:ring-red-100"
                        : "border-gray-300 focus:border-indigo-300 focus:ring-indigo-100"
                    }`}
                  />
                  {swaggerError && (
                    <p className="mt-1.5 text-xs text-red-600">
                      {swaggerError}
                    </p>
                  )}
                </div>
              )}
              {detail.auth?.enabled && (
                <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
                  {detail.type === "CODE_PACKAGE"
                    ? "当前工具已配置访问认证，本页仅修改描述，保持认证配置不变。"
                    : "当前工具已启用上游认证。出于安全考虑凭据不会回显，本页保存时保持现有认证配置不变。"}
                </div>
              )}
            </div>
            <div className="mt-8 flex justify-end gap-2 border-t pt-5">
              <Button
                type="button"
                variant="outline"
                disabled={submitting}
                onClick={() => navigate("/tools")}
              >
                取消
              </Button>
              <Button
                type="button"
                disabled={
                  submitting ||
                  Boolean(swaggerError) ||
                  !isEditableMcpType(detail.type)
                }
                onClick={() => void submit()}
              >
                {submitting ? "保存中..." : "保存"}
              </Button>
            </div>
          </div>
        )}
      </main>
    </div>
  );
};
