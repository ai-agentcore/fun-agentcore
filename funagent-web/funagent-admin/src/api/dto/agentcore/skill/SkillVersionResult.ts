// Generated from AgentCore GetSkillVersionDetailResponseBody.GetSkillVersionDetailResponseBodyData. Do not edit manually.

export interface SkillVersionResult {
  description?: string;
  name?: string;
  resource?: Record<string, SkillVersionResultDataResourceValue>;
  skillMd?: string;
  workspaceId?: string;
}

export interface SkillVersionResultDataResourceValue {
  content?: string;
  metadata?: Record<string, unknown>;
  name?: string;
  type?: string;
}
