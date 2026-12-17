// Generated from AgentCore GetSkillDetailResponseBody.GetSkillDetailResponseBodyData. Do not edit manually.

export interface SkillResult {
  bizTags?: string;
  description?: string;
  downloadCount?: number;
  draftMode?: string;
  editingVersion?: string;
  enable?: boolean;
  from?: string;
  labels?: Record<string, string>;
  name?: string;
  onlineCnt?: number;
  owner?: string;
  reviewingVersion?: string;
  scope?: string;
  updateTime?: number;
  versions?: Array<SkillResultVersions>;
  workspaceId?: string;
  writeable?: boolean;
}

export interface SkillResultVersions {
  author?: string;
  commitMsg?: string;
  contentMd5?: string;
  createTime?: number;
  description?: string;
  downloadCount?: number;
  publishPipelineInfo?: string;
  status?: string;
  updateTime?: number;
  version?: string;
}
