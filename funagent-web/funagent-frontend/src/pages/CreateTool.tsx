import React, { useMemo, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { createAgentCoreMcpServer } from "../api/agentCoreTools";
import type { CreateMcpParam } from "../api/dto/agentcore";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";

type McpType = "DIRECT_PROXY" | "HTTP_TO_MCP";
type DirectProtocol = "StreamableHTTP" | "SSE";
type HttpAuthType = "apiKey" | "bearer" | "basic";

function validHttpUrl(value: string): boolean {
  try {
    const url = new URL(value);
    return url.protocol === "http:" || url.protocol === "https:";
  } catch {
    return false;
  }
}

function newClientToken(): string | undefined {
  return typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : undefined;
}

export const CreateTool: React.FC = () => {
  const navigate = useNavigate();
  const { showSuccess, showError } = useAlert();
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const [type, setType] = useState<McpType>("DIRECT_PROXY");
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [address, setAddress] = useState("");
  const [protocol, setProtocol] = useState<DirectProtocol>("StreamableHTTP");
  const [swaggerConfig, setSwaggerConfig] = useState("");
  const [authEnabled, setAuthEnabled] = useState(false);
  const [directAuthName, setDirectAuthName] = useState("Authorization");
  const [directAuthValue, setDirectAuthValue] = useState("");
  const [httpAuthId, setHttpAuthId] = useState("");
  const [httpAuthType, setHttpAuthType] = useState<HttpAuthType>("apiKey");
  const [httpAuthName, setHttpAuthName] = useState("X-API-Key");
  const [httpAuthPosition, setHttpAuthPosition] = useState<"header" | "query">(
    "header",
  );
  const [httpAuthCredential, setHttpAuthCredential] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const swaggerError = useMemo(() => {
    if (type !== "HTTP_TO_MCP" || !swaggerConfig.trim()) return null;
    try {
      const parsed = JSON.parse(swaggerConfig) as unknown;
      return parsed && typeof parsed === "object" && !Array.isArray(parsed)
        ? null
        : "OpenAPI 文档必须是 JSON 对象";
    } catch {
      return "请输入合法的 JSON 格式 OpenAPI 文档";
    }
  }, [swaggerConfig, type]);

  const submit = async () => {
    if (!workspaceId) {
      showError({ message: "请先选择有权限的工作空间" });
      return;
    }
    if (!name.trim()) {
      showError({ message: "请输入工具名称" });
      return;
    }
    if (!address.trim() || !validHttpUrl(address.trim())) {
      showError({ message: "请输入有效的 HTTP 或 HTTPS 地址" });
      return;
    }
    if (type === "HTTP_TO_MCP" && (!swaggerConfig.trim() || swaggerError)) {
      showError({
        message: swaggerError ?? "HTTP 转 MCP 必须提供 OpenAPI 文档",
      });
      return;
    }
    if (authEnabled) {
      if (
        type === "DIRECT_PROXY" &&
        (!directAuthName.trim() || !directAuthValue)
      ) {
        showError({ message: "请输入认证请求头名称和凭据" });
        return;
      }
      if (
        type === "HTTP_TO_MCP" &&
        (!httpAuthId.trim() ||
          !httpAuthCredential ||
          (httpAuthType === "apiKey" && !httpAuthName.trim()))
      ) {
        showError({ message: "请完整填写 HTTP 认证配置" });
        return;
      }
    }

    const body: CreateMcpParam = {
      name: name.trim(),
      description: description.trim() || undefined,
      type,
      protocol: type === "DIRECT_PROXY" ? protocol : "HTTP",
      addresses: [address.trim()],
      swaggerConfig: type === "HTTP_TO_MCP" ? swaggerConfig.trim() : undefined,
    };
    if (authEnabled) {
      body.auth =
        type === "DIRECT_PROXY"
          ? {
              enabled: true,
              directProxy: {
                name: directAuthName.trim(),
                value: directAuthValue,
              },
            }
          : {
              enabled: true,
              httpToMcp: [
                {
                  id: httpAuthId.trim(),
                  type: httpAuthType,
                  credential: httpAuthCredential,
                  ...(httpAuthType === "apiKey"
                    ? {
                        name: httpAuthName.trim(),
                        position: httpAuthPosition,
                      }
                    : {}),
                },
              ],
            };
    }

    setSubmitting(true);
    try {
      await createAgentCoreMcpServer(workspaceId, body, newClientToken());
      showSuccess("工具创建成功");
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
            <h1 className="text-xl font-semibold text-gray-900">创建工具</h1>
            <p className="mt-1 text-sm text-gray-500">
              连接已有 MCP Server，或将 OpenAPI 服务转换为 MCP
            </p>
          </div>
        </div>
      </header>

      <main className="min-h-0 flex-1 overflow-y-auto p-6 md:p-8">
        <div className="mx-auto max-w-3xl rounded-2xl border border-gray-200 bg-white p-7 shadow-sm">
          <div className="space-y-6">
            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                创建方式 <span className="text-red-500">*</span>
              </label>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {(
                  [
                    ["DIRECT_PROXY", "连接 MCP", "连接已有的远程 MCP Server"],
                    ["HTTP_TO_MCP", "HTTP 转 MCP", "通过 OpenAPI 文档生成工具"],
                  ] as const
                ).map(([value, label, hint]) => (
                  <button
                    key={value}
                    type="button"
                    onClick={() => setType(value)}
                    className={`rounded-xl border p-4 text-left transition-colors ${
                      type === value
                        ? "border-indigo-400 bg-indigo-50 ring-1 ring-indigo-200"
                        : "border-gray-200 hover:border-gray-300"
                    }`}
                  >
                    <span className="block text-sm font-semibold text-gray-900">
                      {label}
                    </span>
                    <span className="mt-1 block text-xs text-gray-500">
                      {hint}
                    </span>
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                工具名称 <span className="text-red-500">*</span>
              </label>
              <Input
                value={name}
                onChange={(event) => setName(event.target.value)}
                placeholder="例如 customer-service-tools"
                maxLength={128}
              />
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                描述
              </label>
              <textarea
                value={description}
                onChange={(event) => setDescription(event.target.value)}
                placeholder="说明这个工具的用途"
                maxLength={1024}
                className="min-h-24 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
              />
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                {type === "DIRECT_PROXY" ? "MCP 服务地址" : "HTTP 服务地址"}{" "}
                <span className="text-red-500">*</span>
              </label>
              <Input
                value={address}
                onChange={(event) => setAddress(event.target.value)}
                placeholder={
                  type === "DIRECT_PROXY"
                    ? "https://example.com/mcp"
                    : "https://api.example.com"
                }
              />
              <p className="mt-1.5 text-xs text-gray-500">
                端口和路径请直接写入完整 URL。
              </p>
            </div>

            {type === "DIRECT_PROXY" && (
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  MCP 协议
                </label>
                <select
                  value={protocol}
                  onChange={(event) =>
                    setProtocol(event.target.value as DirectProtocol)
                  }
                  className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
                >
                  <option value="StreamableHTTP">Streamable HTTP</option>
                  <option value="SSE">SSE</option>
                </select>
              </div>
            )}

            {type === "HTTP_TO_MCP" && (
              <div>
                <label className="mb-2 block text-sm font-medium text-gray-900">
                  OpenAPI 文档 <span className="text-red-500">*</span>
                </label>
                <textarea
                  value={swaggerConfig}
                  onChange={(event) => setSwaggerConfig(event.target.value)}
                  placeholder={'{"openapi":"3.0.0","info":{...},"paths":{...}}'}
                  spellCheck={false}
                  className={`min-h-64 w-full resize-y rounded-lg border p-3 font-mono text-xs outline-none focus:ring-2 ${
                    swaggerError
                      ? "border-red-300 focus:ring-red-100"
                      : "border-gray-300 focus:border-indigo-300 focus:ring-indigo-100"
                  }`}
                />
                <p
                  className={`mt-1.5 text-xs ${
                    swaggerError ? "text-red-600" : "text-gray-500"
                  }`}
                >
                  {swaggerError ??
                    "平台将根据该 OpenAPI 文档生成可以被 Agent 使用的工具。"}
                </p>
              </div>
            )}

            <div className="rounded-xl border border-gray-200 p-4">
              <label className="flex cursor-pointer items-center justify-between gap-3">
                <span>
                  <span className="block text-sm font-medium text-gray-900">
                    上游服务认证
                  </span>
                  <span className="mt-1 block text-xs text-gray-500">
                    凭据只用于访问上游服务，创建后不会回显。
                  </span>
                </span>
                <input
                  type="checkbox"
                  checked={authEnabled}
                  onChange={(event) => setAuthEnabled(event.target.checked)}
                  className="h-4 w-4 rounded border-gray-300 text-indigo-600"
                />
              </label>

              {authEnabled && type === "DIRECT_PROXY" && (
                <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div>
                    <label className="mb-1.5 block text-xs font-medium text-gray-700">
                      请求头名称
                    </label>
                    <Input
                      value={directAuthName}
                      onChange={(event) =>
                        setDirectAuthName(event.target.value)
                      }
                      placeholder="Authorization"
                    />
                  </div>
                  <div>
                    <label className="mb-1.5 block text-xs font-medium text-gray-700">
                      凭据
                    </label>
                    <Input
                      type="password"
                      value={directAuthValue}
                      onChange={(event) =>
                        setDirectAuthValue(event.target.value)
                      }
                      placeholder="Bearer ..."
                    />
                  </div>
                </div>
              )}

              {authEnabled && type === "HTTP_TO_MCP" && (
                <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div>
                    <label className="mb-1.5 block text-xs font-medium text-gray-700">
                      认证方案 ID
                    </label>
                    <Input
                      value={httpAuthId}
                      onChange={(event) => setHttpAuthId(event.target.value)}
                      placeholder="api-key-auth"
                    />
                  </div>
                  <div>
                    <label className="mb-1.5 block text-xs font-medium text-gray-700">
                      认证类型
                    </label>
                    <select
                      value={httpAuthType}
                      onChange={(event) =>
                        setHttpAuthType(event.target.value as HttpAuthType)
                      }
                      className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm"
                    >
                      <option value="apiKey">API Key</option>
                      <option value="bearer">Bearer Token</option>
                      <option value="basic">Basic</option>
                    </select>
                  </div>
                  {httpAuthType === "apiKey" && (
                    <>
                      <div>
                        <label className="mb-1.5 block text-xs font-medium text-gray-700">
                          参数名称
                        </label>
                        <Input
                          value={httpAuthName}
                          onChange={(event) =>
                            setHttpAuthName(event.target.value)
                          }
                          placeholder="X-API-Key"
                        />
                      </div>
                      <div>
                        <label className="mb-1.5 block text-xs font-medium text-gray-700">
                          参数位置
                        </label>
                        <select
                          value={httpAuthPosition}
                          onChange={(event) =>
                            setHttpAuthPosition(
                              event.target.value as "header" | "query",
                            )
                          }
                          className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm"
                        >
                          <option value="header">请求头</option>
                          <option value="query">查询参数</option>
                        </select>
                      </div>
                    </>
                  )}
                  <div className="sm:col-span-2">
                    <label className="mb-1.5 block text-xs font-medium text-gray-700">
                      凭据
                    </label>
                    <Input
                      type="password"
                      value={httpAuthCredential}
                      onChange={(event) =>
                        setHttpAuthCredential(event.target.value)
                      }
                      placeholder="输入上游服务凭据"
                    />
                  </div>
                </div>
              )}
            </div>
          </div>

          <div className="mt-7 flex justify-end gap-3 border-t border-gray-100 pt-5">
            <Button
              type="button"
              variant="outline"
              onClick={() => navigate("/tools")}
            >
              取消
            </Button>
            <Button
              type="button"
              className="bg-gray-900 text-white hover:bg-gray-800"
              disabled={
                submitting ||
                workspacesLoading ||
                !workspaceId ||
                !name.trim() ||
                !address.trim() ||
                (type === "HTTP_TO_MCP" &&
                  (!swaggerConfig.trim() || Boolean(swaggerError)))
              }
              onClick={() => void submit()}
            >
              {submitting ? "创建中..." : "创建"}
            </Button>
          </div>
        </div>
      </main>
    </div>
  );
};
