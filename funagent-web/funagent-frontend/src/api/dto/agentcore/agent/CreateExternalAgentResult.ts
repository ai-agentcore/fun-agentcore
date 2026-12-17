// Generated from AgentCore CreateExternalAgentResponseBody.CreateExternalAgentResponseBodyData. Do not edit manually.

export interface CreateExternalAgentResult {
  agentId?: string;
  configuredSkills?: Array<CreateExternalAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  externalAgentStatus?: CreateExternalAgentResultExternalAgentStatus;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: CreateExternalAgentResultModel;
  modelSource?: string;
  name?: string;
  regionId?: string;
  runtime?: string;
  skills?: Array<CreateExternalAgentResultSkills>;
  status?: string;
  template?: CreateExternalAgentResultTemplate;
  tools?: Array<CreateExternalAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CreateExternalAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateExternalAgentResultConfiguredSkillsVersionSelector;
}

export interface CreateExternalAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateExternalAgentResultExternalAgentStatus {
  heartbeatStatus?: string;
  lastActiveAt?: string;
  lastHeartbeat?: string;
  localIP?: string;
  runtime?: string;
}

export interface CreateExternalAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: CreateExternalAgentResultModelQuota;
}

export interface CreateExternalAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface CreateExternalAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateExternalAgentResultSkillsVersionSelector;
}

export interface CreateExternalAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateExternalAgentResultTemplate {
  aiRegistry?: CreateExternalAgentResultTemplateAiRegistry;
}

export interface CreateExternalAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface CreateExternalAgentResultTools {
  name?: string;
  type?: string;
}
