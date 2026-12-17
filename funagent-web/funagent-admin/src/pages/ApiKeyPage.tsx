import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  Plus,
  Copy,
  Trash2,
  ExternalLink,
  Check,
  ToggleLeft,
  ToggleRight,
  Key,
  AlertTriangle,
  BookOpen,
  Terminal,
} from "lucide-react";
import { Button } from "../components/ui/button";
import { toast } from "sonner";
import {
  ApiKeyItem,
  createApiKey,
  deleteApiKey,
  listApiKeys,
  updateApiKey,
} from "../services/apiKey";
import { apiUrl } from "../config/api";

/** 列表中的简短展示，缺省时占位 */
const maskedApiKeyForList = (k: ApiKeyItem): string => {
  const p = k.prefix?.trim();
  if (p) return p;
  return "fak_••••••••";
};

const ApiKeyPage: React.FC = () => {
  const [keys, setKeys] = useState<ApiKeyItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState<string | null>(
    null
  );
  /** 启用 / 禁用二次确认：待操作的一条 Key */
  const [toggleConfirmKey, setToggleConfirmKey] = useState<ApiKeyItem | null>(
    null
  );
  const [toggleSubmitting, setToggleSubmitting] = useState(false);
  const [newKeyName, setNewKeyName] = useState("");
  const [newKeyExpire, setNewKeyExpire] = useState<string>("");
  const [creating, setCreating] = useState(false);
  const [createdKey, setCreatedKey] = useState<string | null>(null);
  /** 刚完成复制反馈：'modal' | 'auth-curl' | `curl-${index}` */
  const [copiedTarget, setCopiedTarget] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<"keys" | "docs">("keys");

  const loadKeys = useCallback(async () => {
    try {
      setLoading(true);
      const data = await listApiKeys();
      setKeys(data);
    } catch (e) {
      toast.error(e instanceof Error ? e.message : "加载失败");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadKeys();
  }, [loadKeys]);

  const handleCreate = async () => {
    if (!newKeyName.trim()) {
      toast.error("请输入 API Key 名称");
      return;
    }
    try {
      setCreating(true);
      const result = await createApiKey({
        name: newKeyName.trim(),
        expireDays: newKeyExpire ? parseInt(newKeyExpire) : undefined,
      });
      setCreatedKey(result.apiKey ?? null);
      void loadKeys();
      toast.success("API Key 创建成功");
    } catch (e) {
      toast.error(e instanceof Error ? e.message : "创建失败");
    } finally {
      setCreating(false);
    }
  };

  const handleToggleStatus = async (key: ApiKeyItem) => {
    try {
      setToggleSubmitting(true);
      const newStatus = key.status === 1 ? 0 : 1;
      await updateApiKey(key.id, { status: newStatus });
      setKeys((prev) =>
        prev.map((k) => (k.id === key.id ? { ...k, status: newStatus } : k))
      );
      setToggleConfirmKey(null);
      toast.success(newStatus === 1 ? "已启用" : "已禁用");
    } catch (e) {
      toast.error(e instanceof Error ? e.message : "操作失败");
    } finally {
      setToggleSubmitting(false);
    }
  };

  const handleDelete = async (keyId: string) => {
    try {
      await deleteApiKey(keyId);
      setKeys((prev) => prev.filter((k) => k.id !== keyId));
      setShowDeleteConfirm(null);
      toast.success("API Key 已删除");
    } catch (e) {
      toast.error(e instanceof Error ? e.message : "删除失败");
    }
  };

  const copyToClipboard = async (
    text: string,
    feedbackId?: string,
    successMessage?: string
  ) => {
    try {
      await navigator.clipboard.writeText(text);
      if (feedbackId != null) {
        setCopiedTarget(feedbackId);
        setTimeout(() => {
          setCopiedTarget((t) => (t === feedbackId ? null : t));
        }, 2000);
      }
      toast.success(successMessage ?? "已复制到剪贴板");
    } catch {
      toast.error("复制失败");
    }
  };

  const authExampleCurl = useMemo(
    () =>
      `curl -X GET '${apiUrl("/manage/users")}' \\\n  -H 'Authorization: Bearer fak_xxxxxxxxxxxxxx'`,
    []
  );

  const formatDate = (dateStr: string | null) => {
    if (!dateStr) return "—";
    try {
      return new Date(dateStr).toLocaleString("zh-CN");
    } catch {
      return dateStr;
    }
  };

  const curlExamples = [
    {
      title: "创建用户组",
      description: "创建一个新的用户组",
      curl: `curl -X POST '${apiUrl("/user-groups")}' \\
  -H 'Authorization: Bearer YOUR_API_KEY' \\
  -H 'Content-Type: application/json' \\
  -d '{
    "name": "开发团队",
    "description": "前端开发团队"
  }'`,
    },
    {
      title: "根据用户组名称查询用户组",
      description:
        "名称须与库中完全一致（区分大小写）。响应 data.id 即为 userGroupId，可填入创建用户等接口",
      curl: `curl -G '${apiUrl("/user-groups/lookup/by-name")}' \\
  --data-urlencode 'name=开发团队' \\
  -H 'Authorization: Bearer YOUR_API_KEY'`,
    },
    {
      title: "创建用户",
      description:
        "在指定用户组下创建用户；userGroupId 可先调用「根据用户组名称查询用户组」从响应 data.id 取得",
      curl: `curl -X POST '${apiUrl("/manage/users")}' \\
  -H 'Authorization: Bearer YOUR_API_KEY' \\
  -H 'Content-Type: application/json' \\
  -d '{
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "userGroupId": "USER_GROUP_ID",
    "initialPassword": "zhangsan@example.com"
  }'`,
    },
    {
      title: "根据用户名查询用户",
      description:
        "用户名须与库中完全一致（区分大小写）。响应 data.id 为 userId，可用于工作空间授权、资源授权和配额接口",
      curl: `curl -G '${apiUrl("/manage/users/lookup/by-username")}' \\
  --data-urlencode 'username=zhangsan' \\
  -H 'Authorization: Bearer YOUR_API_KEY'`,
    },
  ];

  return (
    <div className="min-h-0 flex-1 overflow-y-auto p-8">
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-gray-900 mb-2">API Key 管理</h1>
        <p className="text-gray-600">
          创建和管理 API Key，通过 API 以编程方式访问管理后台功能
        </p>
      </div>

      <div className="flex space-x-1 mb-6 bg-gray-100 p-1 rounded-lg w-fit">
        <button
          onClick={() => setActiveTab("keys")}
          className={`px-4 py-2 text-sm font-medium rounded-md transition-colors ${
            activeTab === "keys"
              ? "bg-white text-gray-900 shadow-sm"
              : "text-gray-600 hover:text-gray-900"
          }`}
        >
          <Key className="w-4 h-4 inline-block mr-1.5 -mt-0.5" />
          API Keys
        </button>
        <button
          onClick={() => setActiveTab("docs")}
          className={`px-4 py-2 text-sm font-medium rounded-md transition-colors ${
            activeTab === "docs"
              ? "bg-white text-gray-900 shadow-sm"
              : "text-gray-600 hover:text-gray-900"
          }`}
        >
          <BookOpen className="w-4 h-4 inline-block mr-1.5 -mt-0.5" />
          API 文档与示例
        </button>
      </div>

      {activeTab === "keys" && (
        <div className="bg-white rounded-lg border border-gray-200">
          <div className="flex items-center justify-between p-6 border-b border-gray-200">
            <div>
              <h2 className="text-lg font-semibold text-gray-900">
                我的 API Keys
              </h2>
              <p className="text-sm text-gray-500 mt-1">
                每个管理员最多创建 10 个 API Key
              </p>
            </div>
            <Button
              onClick={() => {
                setNewKeyName("");
                setNewKeyExpire("");
                setCreatedKey(null);
                setShowCreateModal(true);
              }}
            >
              <Plus className="w-4 h-4 mr-1.5" />
              创建 API Key
            </Button>
          </div>

          {loading ? (
            <div className="flex items-center justify-center py-12 text-sm text-gray-500">
              加载中...
            </div>
          ) : keys.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-16 text-center">
              <Key className="w-12 h-12 text-gray-300 mb-4" />
              <p className="text-sm text-gray-500 mb-1">暂无 API Key</p>
              <p className="text-xs text-gray-400">
                创建一个 API Key 来通过 API 访问管理功能
              </p>
            </div>
          ) : (
            <div className="divide-y divide-gray-100">
              {keys.map((key) => (
                <div
                  key={key.id}
                  className="flex items-center gap-4 px-6 py-4 hover:bg-gray-50 transition-colors"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span className="truncate text-sm font-medium text-gray-900">
                        {key.name}
                      </span>
                      <span
                        className={`inline-flex shrink-0 items-center rounded-full px-2 py-0.5 text-xs font-medium ${
                          key.status === 1
                            ? "bg-green-50 text-green-700"
                            : "bg-gray-100 text-gray-500"
                        }`}
                      >
                        {key.status === 1 ? "启用" : "禁用"}
                      </span>
                      {key.expiresAt &&
                        new Date(key.expiresAt) < new Date() && (
                          <span className="inline-flex shrink-0 items-center rounded-full bg-red-50 px-2 py-0.5 text-xs font-medium text-red-700">
                            已过期
                          </span>
                        )}
                    </div>
                    <div className="mt-1.5 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-gray-400">
                      <span className="inline-flex items-center gap-1.5">
                        <code className="rounded bg-gray-100 px-1.5 py-0.5 font-mono text-gray-500">
                          {maskedApiKeyForList(key)}
                        </code>
                      </span>
                      <span className="text-gray-300">·</span>
                      <span>创建于 {formatDate(key.createdAt)}</span>
                      {key.lastUsedAt && (
                        <>
                          <span className="text-gray-300">·</span>
                          <span>最近使用 {formatDate(key.lastUsedAt)}</span>
                        </>
                      )}
                      {key.expiresAt && (
                        <>
                          <span className="text-gray-300">·</span>
                          <span>过期时间 {formatDate(key.expiresAt)}</span>
                        </>
                      )}
                    </div>
                  </div>

                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      onClick={() => setToggleConfirmKey(key)}
                      className="p-1.5 hover:bg-gray-100 rounded-md transition-colors"
                      title={key.status === 1 ? "禁用" : "启用"}
                    >
                      {key.status === 1 ? (
                        <ToggleRight className="h-5 w-5 text-gray-700" />
                      ) : (
                        <ToggleLeft className="h-5 w-5 text-gray-500" />
                      )}
                    </button>
                    <button
                      onClick={() => setShowDeleteConfirm(key.id)}
                      className="rounded-md p-1.5 transition-colors hover:bg-gray-100"
                      title="删除"
                    >
                      <Trash2 className="h-4 w-4 text-gray-600" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === "docs" && (
        <div className="space-y-6">
          <div className="bg-white rounded-lg border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900 mb-3">
              API 文档
            </h2>
            <p className="text-sm text-gray-600 mb-4">
              系统提供完整的 Swagger API
              文档，包含所有可用接口的详细说明、参数定义和返回值格式。
            </p>
            <a
              href={apiUrl("/funagent/swagger-ui/index.html")}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center px-4 py-2.5 bg-gray-900 text-white rounded-lg text-sm font-medium hover:bg-gray-800 transition-colors"
            >
              <ExternalLink className="w-4 h-4 mr-2" />
              查看完整 Swagger API 文档
            </a>
          </div>

          <div className="bg-white rounded-lg border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900 mb-3">
              认证方式
            </h2>
            <div className="bg-gray-50 rounded-lg p-4 border border-gray-200 space-y-3">
              <p className="text-sm text-gray-700">
                所有管理员 API 支持通过{" "}
                <code className="text-xs bg-gray-200 px-1.5 py-0.5 rounded font-mono">
                  Authorization: Bearer
                </code>{" "}
                头部传递 API Key 进行认证：
              </p>
              <div className="border border-gray-200 rounded-lg overflow-hidden">
                <div className="flex items-center justify-between gap-2 px-3 py-2 bg-gray-100 border-b border-gray-200">
                  <span className="text-xs font-medium text-gray-600">
                    curl 示例
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      void copyToClipboard(authExampleCurl, "auth-curl")
                    }
                    className="inline-flex shrink-0 items-center gap-1.5 rounded-md border border-gray-300 bg-white px-2.5 py-1.5 text-xs font-medium text-gray-700 shadow-sm hover:bg-gray-50"
                    title="一键复制"
                  >
                    {copiedTarget === "auth-curl" ? (
                      <Check className="h-3.5 w-3.5 text-gray-800" />
                    ) : (
                      <Copy className="h-3.5 w-3.5 text-gray-600" />
                    )}
                    复制
                  </button>
                </div>
                <div className="overflow-x-auto bg-gray-900 p-4">
                  <pre className="whitespace-pre font-mono text-sm text-gray-300">
                    {authExampleCurl}
                  </pre>
                </div>
              </div>
              <div className="flex items-start space-x-2 mt-3">
                <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-gray-500" />
                <p className="text-xs text-gray-600">
                  API Key
                  拥有管理员的完整权限，请妥善保管，不要在前端代码或公开仓库中暴露。
                </p>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-lg border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900 mb-4">
              <Terminal className="w-5 h-5 inline-block mr-2 -mt-0.5" />
              curl 示例
            </h2>
            <p className="text-sm text-gray-600 mb-4">
              以下示例中的{" "}
              <code className="text-xs bg-gray-100 px-1.5 py-0.5 rounded font-mono">
                YOUR_API_KEY
              </code>{" "}
              请替换为你创建的实际 API Key。
            </p>
            <div className="space-y-6">
              {curlExamples.map((example, index) => {
                const copyId = `curl-${index}`;
                return (
                  <div
                    key={index}
                    className="overflow-hidden rounded-lg border border-gray-200"
                  >
                    <div className="flex items-start justify-between gap-3 border-b border-gray-200 bg-gray-50 px-4 py-3">
                      <div className="min-w-0 flex-1">
                        <h3 className="text-sm font-semibold text-gray-900">
                          {index + 1}. {example.title}
                        </h3>
                        <p className="mt-0.5 text-xs text-gray-500">
                          {example.description}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() =>
                          void copyToClipboard(example.curl, copyId)
                        }
                        className="inline-flex shrink-0 items-center gap-1.5 rounded-md border border-gray-300 bg-white px-2.5 py-1.5 text-xs font-medium text-gray-700 shadow-sm hover:bg-gray-50"
                        title="一键复制"
                      >
                        {copiedTarget === copyId ? (
                          <Check className="h-3.5 w-3.5 text-gray-800" />
                        ) : (
                          <Copy className="h-3.5 w-3.5 text-gray-600" />
                        )}
                        复制
                      </button>
                    </div>
                    <div className="overflow-x-auto bg-gray-900 p-4">
                      <pre className="whitespace-pre font-mono text-sm text-gray-300">
                        {example.curl}
                      </pre>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* 创建 API Key 弹窗 */}
      {showCreateModal && (
        <div className="fixed inset-0 z-50 overflow-hidden">
          <div
            className="absolute inset-0 bg-black bg-opacity-50"
            onClick={() => !createdKey && setShowCreateModal(false)}
          />
          <div className="absolute left-1/2 top-1/2 transform -translate-x-1/2 -translate-y-1/2 w-[520px] bg-white rounded-lg shadow-xl">
            <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
              <h3 className="text-lg font-semibold text-gray-900">
                {createdKey ? "API Key 已创建" : "创建 API Key"}
              </h3>
            </div>
            <div className="px-6 py-5 space-y-4">
              {createdKey ? (
                <>
                  <div className="p-3 bg-amber-50 border border-amber-200 rounded-lg">
                    <div className="flex items-start space-x-2">
                      <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-gray-500" />
                      <p className="text-xs text-gray-700">
                        请先复制并保存到安全的地方。
                      </p>
                    </div>
                  </div>
                  <div className="relative">
                    <div className="bg-gray-50 border border-gray-200 rounded-lg p-3 pr-10">
                      <code className="text-sm font-mono text-gray-900 break-all">
                        {createdKey}
                      </code>
                    </div>
                    <button
                      onClick={() =>
                        void copyToClipboard(createdKey, "modal-key")
                      }
                      className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1.5 transition-colors hover:bg-gray-200"
                      title="复制"
                    >
                      {copiedTarget === "modal-key" ? (
                        <Check className="h-4 w-4 text-gray-800" />
                      ) : (
                        <Copy className="h-4 w-4 text-gray-600" />
                      )}
                    </button>
                  </div>
                </>
              ) : (
                <>
                  <div>
                    <label className="text-sm font-medium text-gray-900 mb-1.5 block">
                      名称 <span className="text-red-500">*</span>
                    </label>
                    <input
                      type="text"
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-gray-900"
                      placeholder="例如：CI/CD 自动化、运维脚本"
                      value={newKeyName}
                      onChange={(e) => setNewKeyName(e.target.value)}
                      maxLength={128}
                    />
                  </div>
                  <div>
                    <label className="text-sm font-medium text-gray-900 mb-1.5 block">
                      有效期（天）
                    </label>
                    <input
                      type="number"
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-gray-900"
                      placeholder="留空或 0 表示永不过期"
                      value={newKeyExpire}
                      onChange={(e) => setNewKeyExpire(e.target.value)}
                      min={0}
                    />
                    <p className="text-xs text-gray-500 mt-1">
                      建议设置有效期以提高安全性
                    </p>
                  </div>
                </>
              )}
            </div>
            <div className="border-t border-gray-200 px-6 py-4 flex justify-end space-x-3">
              {createdKey ? (
                <Button
                  onClick={() => {
                    setShowCreateModal(false);
                    setCreatedKey(null);
                  }}
                >
                  完成
                </Button>
              ) : (
                <>
                  <Button
                    variant="outline"
                    onClick={() => setShowCreateModal(false)}
                  >
                    取消
                  </Button>
                  <Button
                    onClick={() => void handleCreate()}
                    disabled={creating || !newKeyName.trim()}
                  >
                    {creating ? "创建中..." : "创建"}
                  </Button>
                </>
              )}
            </div>
          </div>
        </div>
      )}

      {/* 启用 / 禁用确认弹窗 */}
      {toggleConfirmKey && (
        <div className="fixed inset-0 z-50 overflow-hidden">
          <div
            className="absolute inset-0 bg-black bg-opacity-50"
            onClick={() => !toggleSubmitting && setToggleConfirmKey(null)}
          />
          <div className="absolute left-1/2 top-1/2 w-[400px] -translate-x-1/2 -translate-y-1/2 transform rounded-lg bg-white shadow-xl">
            <div className="px-6 py-5">
              <div className="mb-3 flex items-center space-x-3">
                <div className="rounded-full bg-gray-100 p-2">
                  <AlertTriangle className="h-5 w-5 text-gray-600" />
                </div>
                <h3 className="text-lg font-semibold text-gray-900">
                  {toggleConfirmKey.status === 1
                    ? "确认禁用 API Key？"
                    : "确认启用 API Key？"}
                </h3>
              </div>
              <p className="mb-2 text-sm font-medium text-gray-900">
                {toggleConfirmKey.name}
              </p>
              <p className="text-sm text-gray-600">
                {toggleConfirmKey.status === 1
                  ? "禁用后，使用该 Key 的接口请求将立即无法通过鉴权，自动化脚本等可能中断。可随时再次启用。"
                  : "启用后，该 Key 将恢复可用于 Authorization: Bearer 调用管理接口。"}
              </p>
            </div>
            <div className="flex justify-end space-x-3 border-t border-gray-200 px-6 py-4">
              <Button
                variant="outline"
                disabled={toggleSubmitting}
                onClick={() => setToggleConfirmKey(null)}
              >
                取消
              </Button>
              <Button
                disabled={toggleSubmitting}
                onClick={() => void handleToggleStatus(toggleConfirmKey)}
              >
                {toggleSubmitting
                  ? "提交中..."
                  : toggleConfirmKey.status === 1
                    ? "确认禁用"
                    : "确认启用"}
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* 删除确认弹窗 */}
      {showDeleteConfirm && (
        <div className="fixed inset-0 z-50 overflow-hidden">
          <div
            className="absolute inset-0 bg-black bg-opacity-50"
            onClick={() => setShowDeleteConfirm(null)}
          />
          <div className="absolute left-1/2 top-1/2 transform -translate-x-1/2 -translate-y-1/2 w-[400px] bg-white rounded-lg shadow-xl">
            <div className="px-6 py-5">
              <div className="flex items-center space-x-3 mb-3">
                <div className="rounded-full bg-gray-100 p-2">
                  <AlertTriangle className="h-5 w-5 text-gray-600" />
                </div>
                <h3 className="text-lg font-semibold text-gray-900">
                  确认删除
                </h3>
              </div>
              <p className="text-sm text-gray-600">
                删除后，使用此 API Key 的所有请求将立即失效。此操作不可撤销。
              </p>
            </div>
            <div className="border-t border-gray-200 px-6 py-4 flex justify-end space-x-3">
              <Button
                variant="outline"
                onClick={() => setShowDeleteConfirm(null)}
              >
                取消
              </Button>
              <Button
                className="bg-red-600 hover:bg-red-700 text-white"
                onClick={() => void handleDelete(showDeleteConfirm)}
              >
                删除
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default ApiKeyPage;
