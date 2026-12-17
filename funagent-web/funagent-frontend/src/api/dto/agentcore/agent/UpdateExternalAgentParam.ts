// Generated from AgentCore UpdateExternalAgentRequest.UpdateExternalAgentRequestBody. Do not edit manually.

export interface UpdateExternalAgentParam {
  description?: string;
  instruction?: string;
  model?: UpdateExternalAgentParamModel;
  modelSource?: string;
  name?: string;
  skills?: Array<UpdateExternalAgentParamSkills>;
  template?: UpdateExternalAgentParamTemplate;
  tools?: Array<UpdateExternalAgentParamTools>;
}

export interface UpdateExternalAgentParamModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: UpdateExternalAgentParamModelQuota;
}

export interface UpdateExternalAgentParamModelQuota {
  enabled?: boolean;
  limitType?: string;
  periodType?: string;
  usageLimit?: number;
}

export interface UpdateExternalAgentParamSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateExternalAgentParamSkillsVersionSelector;
}

export interface UpdateExternalAgentParamSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateExternalAgentParamTemplate {
  aiRegistry?: UpdateExternalAgentParamTemplateAiRegistry;
}

export interface UpdateExternalAgentParamTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface UpdateExternalAgentParamTools {
  name?: string;
  type?: string;
}
