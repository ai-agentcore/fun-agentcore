// Generated from AgentCore UpdateManagedAgentRequest.UpdateManagedAgentRequestBody. Do not edit manually.

export interface UpdateManagedAgentParam {
  accessMode?: string;
  accessScope?: string;
  agenticFsMounts?: Array<UpdateManagedAgentParamAgenticFsMounts>;
  description?: string;
  environment?: UpdateManagedAgentParamEnvironment;
  harness?: UpdateManagedAgentParamHarness;
  instruction?: string;
  model?: UpdateManagedAgentParamModel;
  name?: string;
  network?: UpdateManagedAgentParamNetwork;
  ossMounts?: Array<UpdateManagedAgentParamOssMounts>;
  promptVariables?: Array<UpdateManagedAgentParamPromptVariables>;
  runtime?: UpdateManagedAgentParamRuntime;
  skills?: Array<UpdateManagedAgentParamSkills>;
  subAgents?: Array<UpdateManagedAgentParamSubAgents>;
  template?: UpdateManagedAgentParamTemplate;
  tools?: Array<UpdateManagedAgentParamTools>;
}

export interface UpdateManagedAgentParamAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface UpdateManagedAgentParamEnvironment {
  credentialReferences?: Array<UpdateManagedAgentParamEnvironmentCredentialReferences>;
  variables?: Array<UpdateManagedAgentParamEnvironmentVariables>;
}

export interface UpdateManagedAgentParamEnvironmentCredentialReferences {
  credentialId?: string;
}

export interface UpdateManagedAgentParamEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface UpdateManagedAgentParamHarness {
  configuration?: UpdateManagedAgentParamHarnessConfiguration;
  type?: string;
}

export interface UpdateManagedAgentParamHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}

export interface UpdateManagedAgentParamModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: UpdateManagedAgentParamModelQuota;
}

export interface UpdateManagedAgentParamModelQuota {
  enabled?: boolean;
  limitType?: string;
  periodType?: string;
  usageLimit?: number;
}

export interface UpdateManagedAgentParamNetwork {
  accessInternet?: UpdateManagedAgentParamNetworkAccessInternet;
  accessVpc?: UpdateManagedAgentParamNetworkAccessVpc;
}

export interface UpdateManagedAgentParamNetworkAccessInternet {
  enabled?: boolean;
}

export interface UpdateManagedAgentParamNetworkAccessVpc {
  enabled?: boolean;
}

export interface UpdateManagedAgentParamOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface UpdateManagedAgentParamPromptVariables {
  defaultValue?: string;
  description?: string;
  name?: string;
}

export interface UpdateManagedAgentParamRuntime {
  compute?: UpdateManagedAgentParamRuntimeCompute;
  hpa?: UpdateManagedAgentParamRuntimeHpa;
  sessionPolicy?: UpdateManagedAgentParamRuntimeSessionPolicy;
}

export interface UpdateManagedAgentParamRuntimeCompute {
  computeClass?: string;
}

export interface UpdateManagedAgentParamRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface UpdateManagedAgentParamRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}

export interface UpdateManagedAgentParamSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateManagedAgentParamSkillsVersionSelector;
}

export interface UpdateManagedAgentParamSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateManagedAgentParamSubAgents {
  instruction?: string;
  name?: string;
  skills?: Array<UpdateManagedAgentParamSubAgentsSkills>;
}

export interface UpdateManagedAgentParamSubAgentsSkills {
  name?: string;
  version?: string;
}

export interface UpdateManagedAgentParamTemplate {
  aiRegistry?: UpdateManagedAgentParamTemplateAiRegistry;
}

export interface UpdateManagedAgentParamTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface UpdateManagedAgentParamTools {
  name?: string;
  type?: string;
}
