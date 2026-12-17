// Generated from AgentCore ListSkillsResponseBody.ListSkillsResponseBodyData. Do not edit manually.

export interface SkillPageResult {
  pageItems?: Array<SkillPageResultPageItems>;
  pageNumber?: number;
  pagesAvailable?: number;
  totalCount?: number;
}

export interface SkillPageResultPageItems {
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
  workspaceId?: string;
  writeable?: boolean;
}
