// Generated from AgentCore GetExternalAgentResponseBody.GetExternalAgentResponseBodyData. Do not edit manually.

export interface ExternalAgentResult {
  agentId?: string;
  configuredSkills?: Array<ExternalAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  externalAgentStatus?: ExternalAgentResultExternalAgentStatus;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: ExternalAgentResultModel;
  modelSource?: string;
  name?: string;
  regionId?: string;
  runtime?: string;
  skills?: Array<ExternalAgentResultSkills>;
  status?: string;
  template?: ExternalAgentResultTemplate;
  tools?: Array<ExternalAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ExternalAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: ExternalAgentResultConfiguredSkillsVersionSelector;
}

export interface ExternalAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface ExternalAgentResultExternalAgentStatus {
  heartbeatStatus?: string;
  lastActiveAt?: string;
  lastHeartbeat?: string;
  localIP?: string;
  runtime?: string;
}

export interface ExternalAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: ExternalAgentResultModelQuota;
}

export interface ExternalAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface ExternalAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: ExternalAgentResultSkillsVersionSelector;
}

export interface ExternalAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface ExternalAgentResultTemplate {
  aiRegistry?: ExternalAgentResultTemplateAiRegistry;
}

export interface ExternalAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface ExternalAgentResultTools {
  name?: string;
  type?: string;
}
