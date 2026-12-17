import React, { useEffect, useRef, useState } from "react";
import { RefreshCw, Upload } from "lucide-react";
import {
  createAgentCoreSkillDraft,
  importAgentCoreSkill,
  prepareAgentCoreSkillImport,
} from "../api/agentCoreSkills";
import type {
  SkillResult,
  SkillUploadPrecheckResult,
} from "../api/dto/agentcore";
import { useAlert, type ErrorModalOptions } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import {
  SKILL_VERSION_PATTERN,
  skillImportBody,
  skillImportProblem,
} from "../utils/skillLifecycle";
import { Button } from "./ui/button";
import { Modal } from "./ui/modal";

interface Props {
  workspaceId: string;
  skill?: SkillResult;
  basedOnVersion?: string;
  importOnly?: boolean;
  onClose: () => void;
  onCreated: (name: string) => void | Promise<void>;
}

const inputClass =
  "mt-1.5 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:border-blue-400";

export function SkillCreateDialog({
  workspaceId,
  skill,
  basedOnVersion,
  importOnly = false,
  onClose,
  onCreated,
}: Props) {
  const { showSuccess } = useAlert();
  const [mode, setMode] = useState<"create" | "import">(
    importOnly ? "import" : "create",
  );
  const [name, setName] = useState(skill?.name ?? "");
  const [description, setDescription] = useState("");
  const [instructions, setInstructions] = useState("");
  const [targetVersion, setTargetVersion] = useState("");
  const [commitMsg, setCommitMsg] = useState("");
  const [prepared, setPrepared] = useState<{
    ossObjectName: string;
    items: SkillUploadPrecheckResult[];
  } | null>(null);
  const [overwriteConfirmed, setOverwriteConfirmed] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [failure, setFailure] = useState<ErrorModalOptions | undefined>();
  const pending = useRef(false);
  const uploadController = useRef<AbortController>();
  const beginRequest = useScopedRequestGuard(workspaceId);
  useEffect(() => () => uploadController.current?.abort(), []);

  const upload = async (file?: File) => {
    uploadController.current?.abort();
    setPrepared(null);
    setOverwriteConfirmed(false);
    setFailure(undefined);
    if (!file) return;
    const isCurrent = beginRequest("upload");
    const controller = new AbortController();
    uploadController.current = controller;
    setUploading(true);
    try {
      const result = await prepareAgentCoreSkillImport(
        workspaceId,
        file,
        controller.signal,
      );
      if (isCurrent()) setPrepared(result);
    } catch (reason) {
      if (isCurrent() && !controller.signal.aborted)
        setFailure(errorToModalOptions(reason) ?? undefined);
    } finally {
      if (isCurrent()) setUploading(false);
    }
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (pending.current || uploading) return;
    setFailure(undefined);
    const isCurrent = beginRequest("save");
    const trimmedName = name.trim();
    try {
      if (mode === "create") {
        if (!/^[a-zA-Z_][a-zA-Z0-9_-]{0,63}$/.test(trimmedName))
          throw new Error(
            "名称需以字母或下划线开头，支持字母、数字、下划线和短横线，最多 64 个字符",
          );
        if (!basedOnVersion && (!description.trim() || !instructions.trim()))
          throw new Error("请填写描述和 Skill 使用说明");
        if (
          basedOnVersion &&
          skill?.draftMode !== "HEAD" &&
          !SKILL_VERSION_PATTERN.test(targetVersion.trim())
        )
          throw new Error("请输入版本号，例如 1.0.1");
      } else {
        if (!prepared) throw new Error("请先上传代码包并完成预检");
        const problem = skillImportProblem(prepared.items, skill?.name);
        if (problem) throw new Error(problem);
        if (
          prepared.items[0].precheckCode === "DRAFT_EXISTS" &&
          !overwriteConfirmed
        )
          throw new Error("请先确认覆盖已有草稿");
      }
      pending.current = true;
      setSaving(true);
      let savedName = trimmedName;
      if (mode === "create") {
        await createAgentCoreSkillDraft(workspaceId, {
          skillName: trimmedName,
          ...(basedOnVersion
            ? {
                basedOnVersion,
                ...(skill?.draftMode !== "HEAD"
                  ? { targetVersion: targetVersion.trim() }
                  : {}),
              }
            : {
                skillCard: JSON.stringify({
                  name: trimmedName,
                  description: description.trim(),
                  skillMd: `---\nname: ${JSON.stringify(trimmedName)}\ndescription: ${JSON.stringify(description.trim())}\n---\n\n${instructions.trim()}\n`,
                }),
              }),
          ...(commitMsg.trim() ? { commitMsg: commitMsg.trim() } : {}),
        });
      } else if (prepared) {
        savedName = prepared.items[0].skillName!;
        await importAgentCoreSkill(
          workspaceId,
          skillImportBody(prepared.ossObjectName, prepared.items[0], commitMsg),
        );
      }
      if (isCurrent()) {
        showSuccess(
          mode === "import" ? "Skill 导入成功" : "Skill 草稿创建成功",
        );
        await onCreated(savedName);
        if (isCurrent()) onClose();
      }
    } catch (reason) {
      if (isCurrent()) setFailure(errorToModalOptions(reason) ?? undefined);
    } finally {
      pending.current = false;
      if (isCurrent()) setSaving(false);
    }
  };

  const problem = prepared
    ? skillImportProblem(prepared.items, skill?.name)
    : undefined;
  const item = prepared?.items[0];
  return (
    <Modal
      isOpen
      onClose={() => {
        if (!saving) onClose();
      }}
      title={
        importOnly
          ? "导入更新 Skill"
          : basedOnVersion
            ? "创建 Skill 草稿"
            : "创建 Skill"
      }
    >
      <form onSubmit={(event) => void submit(event)} className="space-y-4">
        {!skill && (
          <div className="flex gap-2" aria-label="创建方式">
            <Button
              type="button"
              variant={mode === "create" ? "default" : "outline"}
              disabled={saving || uploading}
              onClick={() => {
                setMode("create");
                setFailure(undefined);
              }}
            >
              在线创建
            </Button>
            <Button
              type="button"
              variant={mode === "import" ? "default" : "outline"}
              disabled={saving || uploading}
              onClick={() => {
                setMode("import");
                setFailure(undefined);
              }}
            >
              导入 ZIP
            </Button>
          </div>
        )}
        {mode === "create" ? (
          <>
            <label className="block text-sm font-medium">
              名称
              <input
                aria-label="Skill 名称"
                className={inputClass}
                value={name}
                maxLength={64}
                disabled={Boolean(skill) || saving}
                onChange={(event) => setName(event.target.value)}
                placeholder="例如 document-helper"
              />
            </label>
            {basedOnVersion ? (
              <>
                <p className="text-sm text-gray-500">
                  基于版本 {basedOnVersion}{" "}
                  创建草稿，保留该版本的说明和资源文件。
                </p>
                {skill?.draftMode !== "HEAD" && (
                  <label className="block text-sm font-medium">
                    新版本号
                    <input
                      aria-label="新版本号"
                      className={inputClass}
                      value={targetVersion}
                      disabled={saving}
                      placeholder="例如 1.0.1"
                      onChange={(event) => setTargetVersion(event.target.value)}
                    />
                  </label>
                )}
              </>
            ) : (
              <>
                <label className="block text-sm font-medium">
                  描述
                  <textarea
                    aria-label="Skill 描述"
                    className={inputClass}
                    rows={2}
                    maxLength={1000}
                    value={description}
                    disabled={saving}
                    onChange={(event) => setDescription(event.target.value)}
                  />
                </label>
                <label className="block text-sm font-medium">
                  使用说明
                  <textarea
                    aria-label="Skill 使用说明"
                    className={`${inputClass} font-mono`}
                    rows={8}
                    value={instructions}
                    disabled={saving}
                    onChange={(event) => setInstructions(event.target.value)}
                    placeholder="使用 Markdown 描述此 Skill 的能力、使用场景和操作步骤"
                  />
                </label>
              </>
            )}
          </>
        ) : (
          <>
            <label className="block text-sm font-medium">
              Skill 代码包
              <input
                aria-label="Skill 代码包"
                type="file"
                accept=".zip,application/zip"
                className={`${inputClass} font-normal`}
                disabled={saving}
                onChange={(event) => void upload(event.target.files?.[0])}
              />
            </label>
            <p className="text-xs leading-5 text-gray-500">
              上传包含一个 Skill 的 ZIP 文件，其中应包含 SKILL.md
              和所需资源文件。
            </p>
            {uploading && (
              <p className="flex items-center gap-2 text-sm text-gray-500">
                <RefreshCw className="h-4 w-4 animate-spin" />
                正在上传并预检...
              </p>
            )}
            {prepared && (
              <div
                className={`rounded-lg p-3 text-sm ${problem ? "bg-red-50 text-red-700" : "bg-gray-50 text-gray-700"}`}
              >
                {problem || (
                  <>
                    <p>名称：{item?.skillName}</p>
                    <p className="mt-1">
                      {item?.precheckCode === "DRAFT_EXISTS"
                        ? "将更新已有草稿"
                        : item?.draftMode === "HEAD" &&
                            item.targetVersion &&
                            item.targetVersion !== "HEAD"
                          ? `导入后将发布正式版本 ${item.targetVersion}`
                          : "预检通过，可以导入"}
                    </p>
                    {item?.targetVersion && item.draftMode !== "HEAD" && (
                      <p className="mt-1">目标版本：{item.targetVersion}</p>
                    )}
                    {item?.reason && <p className="mt-1">{item.reason}</p>}
                  </>
                )}
              </div>
            )}
            {!problem && item?.precheckCode === "DRAFT_EXISTS" && (
              <label className="flex items-start gap-2 text-sm">
                <input
                  type="checkbox"
                  className="mt-1"
                  checked={overwriteConfirmed}
                  disabled={saving}
                  onChange={(event) =>
                    setOverwriteConfirmed(event.target.checked)
                  }
                />
                我确认覆盖「{item.skillName}」的草稿内容
              </label>
            )}
          </>
        )}
        <label className="block text-sm font-medium">
          变更说明（可选）
          <input
            className={inputClass}
            value={commitMsg}
            disabled={saving}
            onChange={(event) => setCommitMsg(event.target.value)}
          />
        </label>
        {failure && (
          <div
            role="alert"
            className="rounded-lg bg-red-50 p-3 text-sm text-red-700"
          >
            <p>{failure.message}</p>
            {failure.requestId && (
              <p className="mt-1 break-all text-xs">
                请求 ID：{failure.requestId}
              </p>
            )}
          </div>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <Button
            type="button"
            variant="outline"
            disabled={saving}
            onClick={onClose}
          >
            取消
          </Button>
          <Button
            type="submit"
            disabled={
              saving ||
              uploading ||
              (mode === "import" &&
                (!prepared ||
                  Boolean(problem) ||
                  (item?.precheckCode === "DRAFT_EXISTS" &&
                    !overwriteConfirmed)))
            }
          >
            {saving ? (
              <RefreshCw className="mr-1.5 h-4 w-4 animate-spin" />
            ) : mode === "import" ? (
              <Upload className="mr-1.5 h-4 w-4" />
            ) : null}
            {mode === "import" ? "确认导入" : "创建草稿"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
