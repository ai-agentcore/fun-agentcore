import { ApiError, postFormData, request } from "./client";
import type {
  CreateSkillDraftParam,
  PublishSkillVersionParam,
  UploadSkillViaOssParam,
} from "./dto/agentcore";
import type { ApiResponse, SkillFileUploadResult } from "./dto/funagent";

const base = (workspaceId: string) =>
  `/developer/workspaces/${encodeURIComponent(workspaceId)}`;
const skillPath = (workspaceId: string, name: string) =>
  `${base(workspaceId)}/skills/${encodeURIComponent(name)}`;

export async function createAgentCoreSkillDraft(
  workspaceId: string,
  body: CreateSkillDraftParam,
): Promise<void> {
  await request<ApiResponse<string>>(`${base(workspaceId)}/skills`, {
    method: "POST",
    body,
  });
}

export async function deleteAgentCoreSkill(
  workspaceId: string,
  name: string,
): Promise<void> {
  await request(skillPath(workspaceId, name), { method: "DELETE" });
}

export async function deleteAgentCoreSkillDraft(
  workspaceId: string,
  name: string,
): Promise<void> {
  await request(`${skillPath(workspaceId, name)}/draft`, { method: "DELETE" });
}

export async function submitAgentCoreSkillVersion(
  workspaceId: string,
  name: string,
  version: string,
): Promise<void> {
  await request(
    `${skillPath(workspaceId, name)}/versions/${encodeURIComponent(version)}/actions/submit`,
    {
      method: "POST",
      body: {},
    },
  );
}

export async function publishAgentCoreSkillVersion(
  workspaceId: string,
  name: string,
  version: string,
  body: PublishSkillVersionParam,
): Promise<void> {
  await request(
    `${skillPath(workspaceId, name)}/versions/${encodeURIComponent(version)}/actions/publish`,
    {
      method: "POST",
      body,
    },
  );
}

export async function redraftAgentCoreSkillVersion(
  workspaceId: string,
  name: string,
  version: string,
): Promise<void> {
  await request(
    `${skillPath(workspaceId, name)}/versions/${encodeURIComponent(version)}/actions/redraft`,
    {
      method: "POST",
      body: {},
    },
  );
}

/** FunAgent transfers the ZIP to OSS and prechecks it; the browser only calls FunAgent. */
export async function prepareAgentCoreSkillImport(
  workspaceId: string,
  file: File,
  signal?: AbortSignal,
): Promise<SkillFileUploadResult> {
  if (!/\.zip$/i.test(file.name) || !file.size)
    throw new Error("请选择非空的 ZIP 代码包");
  const form = new FormData();
  form.append("file", file);
  const raw = await postFormData<ApiResponse<SkillFileUploadResult>>(
    `${base(workspaceId)}/skill-actions/upload`,
    form,
    { signal },
  );
  if (raw.successResponse === false)
    throw new ApiError(raw.message || raw.code, {
      code: raw.code,
      requestId: raw.requestId,
    });
  return raw.data!;
}

export async function importAgentCoreSkill(
  workspaceId: string,
  body: UploadSkillViaOssParam,
): Promise<void> {
  await request<ApiResponse<string>>(
    `${base(workspaceId)}/skill-actions/upload-via-oss`,
    {
      method: "POST",
      body,
    },
  );
}
