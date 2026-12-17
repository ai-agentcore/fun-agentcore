import React, { useMemo, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { createAgentCoreMemoryStore } from "../api/agentCoreMemories";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";

const MEMORY_STORE_NAME_PATTERN = /^[a-z0-9](?:[a-z0-9-]{0,62}[a-z0-9])?$/;

export const CreateMemory: React.FC = () => {
  const navigate = useNavigate();
  const { showSuccess, showError } = useAlert();
  const { currentWorkspaceId: workspaceId, loading: workspacesLoading } =
    useWorkspace();
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const nameError = useMemo(() => {
    if (!name) return null;
    if (name.length > 64) return "名称不能超过 64 个字符";
    if (!MEMORY_STORE_NAME_PATTERN.test(name)) {
      return "仅允许小写字母、数字和连字符，且不能以连字符开头或结尾";
    }
    return null;
  }, [name]);

  const submit = async () => {
    if (!workspaceId) {
      showError({ message: "请先选择有权限的工作空间" });
      return;
    }
    if (!name.trim() || nameError) {
      showError({ message: nameError ?? "请输入记忆名称" });
      return;
    }
    setSubmitting(true);
    try {
      await createAgentCoreMemoryStore(workspaceId, {
        memoryStoreName: name.trim(),
        description: description.trim() || undefined,
      });
      showSuccess("记忆创建成功");
      navigate("/memory");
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
            onClick={() => navigate("/memory")}
            className="rounded-lg p-2 hover:bg-gray-50"
            aria-label="返回"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div>
            <h1 className="text-xl font-semibold text-gray-900">创建记忆</h1>
            <p className="mt-1 text-sm text-gray-500">
              在当前工作空间中创建记忆
            </p>
          </div>
        </div>
      </header>

      <main className="min-h-0 flex-1 overflow-y-auto p-6 md:p-8">
        <div className="mx-auto max-w-3xl rounded-2xl border border-gray-200 bg-white p-7 shadow-sm">
          <div className="space-y-6">
            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                记忆名称 <span className="text-red-500">*</span>
              </label>
              <Input
                value={name}
                onChange={(event) => setName(event.target.value.toLowerCase())}
                placeholder="例如 customer-support-memory"
                maxLength={64}
                aria-invalid={Boolean(nameError)}
              />
              <div className="mt-1.5 flex justify-between gap-3 text-xs">
                <span className={nameError ? "text-red-600" : "text-gray-500"}>
                  {nameError ?? "创建后不可修改；仅允许小写字母、数字和连字符"}
                </span>
                <span className="shrink-0 text-gray-400">{name.length}/64</span>
              </div>
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-900">
                描述
              </label>
              <textarea
                value={description}
                onChange={(event) => setDescription(event.target.value)}
                placeholder="说明这个记忆的用途"
                maxLength={1024}
                className="min-h-24 w-full resize-y rounded-lg border border-gray-300 p-3 text-sm outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100"
              />
              <p className="mt-1 text-right text-xs text-gray-400">
                {description.length}/1024
              </p>
            </div>

          </div>

          <div className="mt-7 flex justify-end gap-3 border-t border-gray-100 pt-5">
            <Button
              type="button"
              variant="outline"
              onClick={() => navigate("/memory")}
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
                !name ||
                Boolean(nameError)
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
