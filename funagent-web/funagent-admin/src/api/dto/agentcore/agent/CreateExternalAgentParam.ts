// Generated from AgentCore CreateExternalAgentRequest.CreateExternalAgentRequestBody. Do not edit manually.

export interface CreateExternalAgentParam {
  description?: string;
  instruction?: string;
  model?: CreateExternalAgentParamModel;
  modelSource?: string;
  name?: string;
  skills?: Array<CreateExternalAgentParamSkills>;
  template?: CreateExternalAgentParamTemplate;
  tools?: Array<CreateExternalAgentParamTools>;
}

export interface CreateExternalAgentParamModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: CreateExternalAgentParamModelQuota;
}

export interface CreateExternalAgentParamModelQuota {
  enabled?: boolean;
  limitType?: string;
  periodType?: string;
  usageLimit?: number;
}

export interface CreateExternalAgentParamSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateExternalAgentParamSkillsVersionSelector;
}

export interface CreateExternalAgentParamSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateExternalAgentParamTemplate {
  aiRegistry?: CreateExternalAgentParamTemplateAiRegistry;
}

export interface CreateExternalAgentParamTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface CreateExternalAgentParamTools {
  name?: string;
  type?: string;
}
