import type {
  SkillResult,
  SkillUploadPrecheckResult,
  UploadSkillViaOssParam,
} from "../api/dto/agentcore";

export const SKILL_VERSION_PATTERN = /^\d+\.\d+\.\d+$/;
export const skillStatus = (value?: string) => value?.toLowerCase() ?? "";
export const isSkillDraft = (status?: string) =>
  skillStatus(status) === "draft";
export const isSkillReview = (status?: string) =>
  ["reviewing", "reviewed"].includes(skillStatus(status));
export const isSkillFormalVersion = (version?: string) =>
  Boolean(version && !["head", "latest"].includes(version.toLowerCase()));
export const skillStatusLabel = (status?: string) =>
  ({
    draft: "草稿",
    reviewing: "审核中",
    reviewed: "审核完成",
    online: "已发布",
    offline: "已下线",
  })[skillStatus(status)] ??
  status ??
  "—";

export function initialSkillVersion(detail: SkillResult): string {
  const versions = detail.versions ?? [];
  return (
    versions.find((item) => item.version === "HEAD")?.version ??
    detail.editingVersion ??
    versions.find((item) => skillStatus(item.status) === "online")?.version ??
    versions[0]?.version ??
    ""
  );
}

export function skillImportProblem(
  items: SkillUploadPrecheckResult[],
  expectedName?: string,
): string | undefined {
  if (items.length !== 1) return "请上传仅包含一个 Skill 的代码包";
  const item = items[0];
  if (!item.skillName) return "代码包缺少 Skill 名称";
  if (expectedName && item.skillName !== expectedName)
    return `代码包中的名称必须为 ${expectedName}`;
  if (
    !["READY", "VERSION_ADJUSTED", "DRAFT_EXISTS"].includes(
      item.precheckCode ?? "",
    )
  ) {
    return (
      item.reason ||
      `代码包暂时无法导入（${item.precheckCode || "未知预检结果"}）`
    );
  }
  return undefined;
}

export function skillImportBody(
  ossObjectName: string,
  item: SkillUploadPrecheckResult,
  commitMsg: string,
): UploadSkillViaOssParam {
  const problem = skillImportProblem([item]);
  if (problem) throw new Error(problem);
  const overwrite = item.precheckCode === "DRAFT_EXISTS";
  // A HEAD overwrite must never include targetVersion: that can publish instead of saving.
  const targetVersion =
    item.draftMode === "HEAD" && overwrite
      ? undefined
      : isSkillFormalVersion(item.targetVersion)
        ? item.targetVersion
        : undefined;
  return {
    ossObjectName,
    overwrite,
    ...(targetVersion ? { targetVersion } : {}),
    ...(commitMsg.trim() ? { commitMsg: commitMsg.trim() } : {}),
  };
}
