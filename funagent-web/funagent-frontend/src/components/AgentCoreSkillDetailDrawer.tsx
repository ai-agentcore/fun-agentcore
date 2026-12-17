import React, { useCallback, useEffect, useRef, useState } from "react";
import { FileText, RefreshCw, Trash2, X } from "lucide-react";
import {
  getAgentCoreSkill,
  getAgentCoreSkillVersion,
  type AgentCoreSkillDetail,
  type AgentCoreSkillSummary,
  type AgentCoreSkillVersionDetail,
} from "../api/agentCoreTools";
import { Button } from "./ui/button";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import {
  deleteAgentCoreSkillDraft,
  publishAgentCoreSkillVersion,
  redraftAgentCoreSkillVersion,
  submitAgentCoreSkillVersion,
} from "../api/agentCoreSkills";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import {
  initialSkillVersion,
  isSkillDraft,
  isSkillFormalVersion,
  isSkillReview,
  SKILL_VERSION_PATTERN,
  skillStatus,
  skillStatusLabel,
} from "../utils/skillLifecycle";
import { SkillCreateDialog } from "./SkillCreateDialog";
import { Modal } from "./ui/modal";

interface AgentCoreSkillDetailDrawerProps {
  isOpen: boolean;
  workspaceId: string;
  skill: AgentCoreSkillSummary | null;
  onClose: () => void;
  onChanged: () => void | Promise<void>;
  onDelete: (name: string) => void;
}

function formatTimestamp(value?: number): string {
  if (!value) return "—";
  const date = new Date(value < 1_000_000_000_000 ? value * 1000 : value);
  return Number.isNaN(date.getTime())
    ? String(value)
    : date.toLocaleString("zh-CN");
}

function parseTags(value?: string): string[] {
  if (!value?.trim()) return [];
  try {
    const parsed = JSON.parse(value) as unknown;
    return Array.isArray(parsed) ? parsed.map(String) : [];
  } catch {
    return value
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean);
  }
}

export const AgentCoreSkillDetailDrawer: React.FC<
  AgentCoreSkillDetailDrawerProps
> = ({ isOpen, workspaceId, skill, onClose, onChanged, onDelete }) => {
  const { showConfirm, closeConfirm, showError, showSuccess } = useAlert();
  const [detail, setDetail] = useState<AgentCoreSkillDetail | null>(null);
  const [versionDetail, setVersionDetail] =
    useState<AgentCoreSkillVersionDetail | null>(null);
  const [selectedVersion, setSelectedVersion] = useState("");
  const [loading, setLoading] = useState(false);
  const [versionLoading, setVersionLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const pending = useRef(false);
  const [editor, setEditor] = useState<"version" | "import" | null>(null);
  const [publishOpen, setPublishOpen] = useState(false);
  const [publishVersion, setPublishVersion] = useState("");
  const [commitMsg, setCommitMsg] = useState("");
  const [updateLatest, setUpdateLatest] = useState(true);
  const beginRequest = useScopedRequestGuard(
    `${isOpen}:${workspaceId}:${skill?.name ?? ""}`,
  );

  const loadVersion = useCallback(
    async (name: string, version: string) => {
      const isCurrent = beginRequest("version");
      if (!version) {
        setVersionDetail(null);
        setVersionLoading(false);
        return;
      }
      setVersionDetail(null);
      setError(null);
      setVersionLoading(true);
      try {
        const nextVersion = await getAgentCoreSkillVersion(
          workspaceId,
          name,
          version,
        );
        if (isCurrent()) setVersionDetail(nextVersion);
      } catch (reason) {
        if (isCurrent()) {
          setError(
            reason instanceof Error ? reason.message : "加载 Skill 版本失败",
          );
        }
      } finally {
        if (isCurrent()) setVersionLoading(false);
      }
    },
    [beginRequest, workspaceId],
  );

  const load = useCallback(async () => {
    if (!skill?.name) return;
    const isCurrent = beginRequest("detail");
    setLoading(true);
    setError(null);
    try {
      const result = await getAgentCoreSkill(workspaceId, skill.name);
      if (!isCurrent()) return;
      setDetail(result);
      const initialVersion = initialSkillVersion(result);
      setSelectedVersion(initialVersion);
      await loadVersion(skill.name, initialVersion);
    } catch (reason) {
      if (isCurrent()) {
        setError(
          reason instanceof Error ? reason.message : "加载 Skill 详情失败",
        );
      }
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [beginRequest, loadVersion, skill, workspaceId]);

  useEffect(() => {
    if (!isOpen || !skill) return;
    setDetail(null);
    setVersionDetail(null);
    setSelectedVersion("");
    setEditor(null);
    setPublishOpen(false);
    void load();
  }, [isOpen, load, skill]);

  const runAction = async (
    action: () => Promise<void>,
    success: string,
    closeAfter = false,
  ) => {
    if (pending.current) return;
    const isCurrent = beginRequest("mutation");
    pending.current = true;
    setBusy(true);
    try {
      await action();
      if (!isCurrent()) return;
      showSuccess(success);
      setPublishOpen(false);
      if (closeAfter) {
        onClose();
        await onChanged();
        return;
      }
      await load();
      if (isCurrent()) await onChanged();
    } catch (reason) {
      if (isCurrent()) {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      }
    } finally {
      pending.current = false;
      setBusy(false);
    }
  };

  const confirmAction = (
    title: string,
    message: string,
    action: () => Promise<void>,
    closeAfter = false,
  ) => {
    const isCurrent = beginRequest("confirm");
    showConfirm({
      title,
      message,
      confirmText: "确定",
      cancelText: "取消",
      onCancel: closeConfirm,
      onConfirm: async () => {
        closeConfirm();
        if (!isCurrent()) return;
        await runAction(action, `${title}成功`, closeAfter);
      },
    });
  };

  if (!isOpen || !skill) return null;
  const shown = detail ?? skill;
  const tags = parseTags(shown.bizTags);
  const resources = Object.entries(versionDetail?.resource ?? {});
  const currentVersion = detail?.versions?.find(
    (item) => item.version === selectedVersion,
  );
  const pendingVersion = detail?.versions?.find(
    (item) => isSkillDraft(item.status) || isSkillReview(item.status),
  );
  const writable =
    detail != null && detail.writeable !== false && !loading && !error;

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
              Skill · {shown.enable === false ? "未启用" : "已启用"}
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
              正在加载 Skill 详情...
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
                    <dt className="text-xs text-gray-500">所有者</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {shown.owner || "—"}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">可见范围</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {shown.scope || "—"}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">更新时间</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {formatTimestamp(shown.updateTime)}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs text-gray-500">下载次数</dt>
                    <dd className="mt-1 text-sm text-gray-900">
                      {shown.downloadCount ?? 0}
                    </dd>
                  </div>
                </dl>
              </section>

              <section>
                <h3 className="mb-2 text-sm font-semibold text-gray-900">
                  描述
                </h3>
                <p className="whitespace-pre-wrap text-sm leading-6 text-gray-700">
                  {shown.description?.trim() || "暂无描述"}
                </p>
                {tags.length > 0 && (
                  <div className="mt-3 flex flex-wrap gap-2">
                    {tags.map((tag) => (
                      <span
                        key={tag}
                        className="rounded-md bg-gray-100 px-2 py-1 text-xs text-gray-600"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>
                )}
              </section>

              <section>
                <div className="mb-3 flex items-center justify-between gap-3">
                  <h3 className="text-sm font-semibold text-gray-900">
                    版本内容
                  </h3>
                  <select
                    value={selectedVersion}
                    onChange={(event) => {
                      const version = event.target.value;
                      setSelectedVersion(version);
                      if (shown.name) void loadVersion(shown.name, version);
                    }}
                    className="h-9 max-w-56 rounded-lg border border-gray-200 bg-white px-3 text-sm"
                    disabled={(detail?.versions?.length ?? 0) === 0}
                  >
                    {(detail?.versions ?? []).map((version) => (
                      <option key={version.version} value={version.version}>
                        {version.version}{" "}
                        {version.status
                          ? `· ${skillStatusLabel(version.status)}`
                          : ""}
                      </option>
                    ))}
                  </select>
                </div>
                {writable && (
                  <div className="mb-3 flex flex-wrap gap-2">
                    {isSkillDraft(currentVersion?.status) && (
                      <>
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy}
                          onClick={() => setEditor("import")}
                        >
                          导入更新草稿
                        </Button>
                        <Button
                          size="sm"
                          disabled={busy}
                          onClick={() =>
                            confirmAction(
                              "提交版本",
                              "提交当前草稿进行审核？",
                              () =>
                                submitAgentCoreSkillVersion(
                                  workspaceId,
                                  skill.name!,
                                  selectedVersion,
                                ),
                            )
                          }
                        >
                          提交版本
                        </Button>
                      </>
                    )}
                    {isSkillReview(currentVersion?.status) && (
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busy}
                        onClick={() =>
                          confirmAction(
                            "撤回为草稿",
                            "撤回当前审核版本，恢复为可编辑草稿？",
                            () =>
                              redraftAgentCoreSkillVersion(
                                workspaceId,
                                skill.name!,
                                selectedVersion,
                              ),
                          )
                        }
                      >
                        撤回为草稿
                      </Button>
                    )}
                    {skillStatus(currentVersion?.status) === "reviewed" && (
                      <Button
                        size="sm"
                        disabled={busy}
                        onClick={() => {
                          setPublishVersion(
                            selectedVersion === "HEAD" ? "" : selectedVersion,
                          );
                          setCommitMsg("");
                          setPublishOpen(true);
                        }}
                      >
                        发布版本
                      </Button>
                    )}
                    {!pendingVersion &&
                      isSkillFormalVersion(selectedVersion) && (
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy}
                          onClick={() => setEditor("version")}
                        >
                          基于此版本创建草稿
                        </Button>
                      )}
                    {pendingVersion && (
                      <Button
                        size="sm"
                        variant="outline"
                        className="text-red-600"
                        disabled={busy}
                        onClick={() =>
                          confirmAction(
                            "删除草稿",
                            "仅删除当前草稿，已发布版本保持不变。若没有已发布版本，Skill 也会删除。",
                            () =>
                              deleteAgentCoreSkillDraft(
                                workspaceId,
                                skill.name!,
                              ),
                            !detail?.versions?.some((item) =>
                              ["online", "offline"].includes(
                                skillStatus(item.status),
                              ),
                            ),
                          )
                        }
                      >
                        删除草稿
                      </Button>
                    )}
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={busy || versionLoading}
                      onClick={() => void load()}
                    >
                      <RefreshCw className="mr-1 h-3.5 w-3.5" />
                      刷新版本
                    </Button>
                  </div>
                )}
                {versionLoading ? (
                  <div className="flex items-center gap-2 py-6 text-sm text-gray-500">
                    <RefreshCw className="h-4 w-4 animate-spin" />
                    正在加载版本内容...
                  </div>
                ) : versionDetail?.skillMd ? (
                  <div className="max-h-96 overflow-y-auto whitespace-pre-wrap rounded-xl border border-gray-100 bg-gray-50/60 p-4 text-sm leading-6 text-gray-700">
                    {versionDetail.skillMd}
                  </div>
                ) : (
                  <p className="rounded-xl border border-dashed border-gray-200 py-8 text-center text-sm text-gray-500">
                    暂无版本说明
                  </p>
                )}
              </section>

              {resources.length > 0 && (
                <section>
                  <h3 className="mb-3 text-sm font-semibold text-gray-900">
                    资源文件
                  </h3>
                  <div className="space-y-2">
                    {resources.map(([key, resource]) => (
                      <div
                        key={key}
                        className="flex items-center gap-3 rounded-lg border border-gray-100 px-3 py-2"
                      >
                        <FileText className="h-4 w-4 text-gray-400" />
                        <span className="min-w-0 flex-1 truncate text-sm text-gray-800">
                          {resource.name || key}
                        </span>
                        <span className="text-xs text-gray-500">
                          {resource.type || "FILE"}
                        </span>
                      </div>
                    ))}
                  </div>
                </section>
              )}
            </div>
          )}
        </div>

        <div className="flex justify-end gap-2 border-t px-6 py-4">
          {writable && (
            <Button
              type="button"
              variant="outline"
              className="text-red-600"
              disabled={busy}
              onClick={() => onDelete(skill.name!)}
            >
              <Trash2 className="mr-1.5 h-4 w-4" />
              删除 Skill
            </Button>
          )}
          <Button type="button" variant="outline" onClick={onClose}>
            关闭
          </Button>
        </div>
      </aside>
      {editor && detail && (
        <SkillCreateDialog
          key={`${workspaceId}:${detail.name}:${editor}`}
          workspaceId={workspaceId}
          skill={detail}
          basedOnVersion={editor === "version" ? selectedVersion : undefined}
          importOnly={editor === "import"}
          onClose={() => setEditor(null)}
          onCreated={async () => {
            await load();
            await onChanged();
          }}
        />
      )}
      {publishOpen && (
        <Modal
          isOpen
          title="发布 Skill 版本"
          onClose={() => {
            if (!busy) setPublishOpen(false);
          }}
        >
          <form
            className="space-y-4"
            onSubmit={(event) => {
              event.preventDefault();
              const version = publishVersion.trim();
              if (!SKILL_VERSION_PATTERN.test(version)) {
                showError({ message: "请输入具体版本号，例如 1.0.0" });
                return;
              }
              if (
                selectedVersion === "HEAD" &&
                detail?.versions?.some((item) => item.version === version)
              ) {
                showError({ message: "该版本号已存在，请使用新的版本号" });
                return;
              }
              void runAction(
                () =>
                  publishAgentCoreSkillVersion(
                    workspaceId,
                    skill.name!,
                    version,
                    {
                      commitMsg: commitMsg.trim() || undefined,
                      updateLatestLabel: updateLatest,
                    },
                  ),
                "版本发布成功",
              );
            }}
          >
            <label className="block text-sm">
              发布版本号
              <input
                aria-label="发布版本号"
                className="mt-2 w-full rounded-lg border px-3 py-2"
                value={publishVersion}
                disabled={busy || selectedVersion !== "HEAD"}
                placeholder="例如 1.0.0"
                onChange={(event) => setPublishVersion(event.target.value)}
              />
            </label>
            <label className="block text-sm">
              发布说明（可选）
              <textarea
                className="mt-2 w-full rounded-lg border px-3 py-2"
                rows={3}
                value={commitMsg}
                disabled={busy}
                onChange={(event) => setCommitMsg(event.target.value)}
              />
            </label>
            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={updateLatest}
                disabled={busy}
                onChange={(event) => setUpdateLatest(event.target.checked)}
              />
              设为最新版本
            </label>
            <div className="flex justify-end gap-2">
              <Button
                type="button"
                variant="outline"
                disabled={busy}
                onClick={() => setPublishOpen(false)}
              >
                取消
              </Button>
              <Button type="submit" disabled={busy}>
                {busy && <RefreshCw className="mr-1.5 h-4 w-4 animate-spin" />}
                发布
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
};
