// Generated from AgentCore UpdateExternalAgentResponseBody.UpdateExternalAgentResponseBodyData. Do not edit manually.

export interface UpdateExternalAgentResult {
  agentId?: string;
  configuredSkills?: Array<UpdateExternalAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  externalAgentStatus?: UpdateExternalAgentResultExternalAgentStatus;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: UpdateExternalAgentResultModel;
  modelSource?: string;
  name?: string;
  regionId?: string;
  runtime?: string;
  skills?: Array<UpdateExternalAgentResultSkills>;
  status?: string;
  template?: UpdateExternalAgentResultTemplate;
  tools?: Array<UpdateExternalAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface UpdateExternalAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateExternalAgentResultConfiguredSkillsVersionSelector;
}

export interface UpdateExternalAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateExternalAgentResultExternalAgentStatus {
  heartbeatStatus?: string;
  lastActiveAt?: string;
  lastHeartbeat?: string;
  localIP?: string;
  runtime?: string;
}

export interface UpdateExternalAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: UpdateExternalAgentResultModelQuota;
}

export interface UpdateExternalAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface UpdateExternalAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateExternalAgentResultSkillsVersionSelector;
}

export interface UpdateExternalAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateExternalAgentResultTemplate {
  aiRegistry?: UpdateExternalAgentResultTemplateAiRegistry;
}

export interface UpdateExternalAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface UpdateExternalAgentResultTools {
  name?: string;
  type?: string;
}
