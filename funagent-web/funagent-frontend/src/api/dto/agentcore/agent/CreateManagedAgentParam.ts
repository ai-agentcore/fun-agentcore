// Generated from AgentCore CreateManagedAgentRequest.CreateManagedAgentRequestBody. Do not edit manually.

export interface CreateManagedAgentParam {
  accessMode?: string;
  accessScope?: string;
  agenticFsMounts?: Array<CreateManagedAgentParamAgenticFsMounts>;
  description?: string;
  environment?: CreateManagedAgentParamEnvironment;
  harness?: CreateManagedAgentParamHarness;
  instruction?: string;
  model?: CreateManagedAgentParamModel;
  name?: string;
  network?: CreateManagedAgentParamNetwork;
  ossMounts?: Array<CreateManagedAgentParamOssMounts>;
  promptVariables?: Array<CreateManagedAgentParamPromptVariables>;
  runtime?: CreateManagedAgentParamRuntime;
  skills?: Array<CreateManagedAgentParamSkills>;
  subAgents?: Array<CreateManagedAgentParamSubAgents>;
  template?: CreateManagedAgentParamTemplate;
  tools?: Array<CreateManagedAgentParamTools>;
}

export interface CreateManagedAgentParamAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface CreateManagedAgentParamEnvironment {
  credentialReferences?: Array<CreateManagedAgentParamEnvironmentCredentialReferences>;
  variables?: Array<CreateManagedAgentParamEnvironmentVariables>;
}

export interface CreateManagedAgentParamEnvironmentCredentialReferences {
  credentialId?: string;
}

export interface CreateManagedAgentParamEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface CreateManagedAgentParamHarness {
  configuration?: CreateManagedAgentParamHarnessConfiguration;
  type?: string;
}

export interface CreateManagedAgentParamHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}

export interface CreateManagedAgentParamModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: CreateManagedAgentParamModelQuota;
}

export interface CreateManagedAgentParamModelQuota {
  enabled?: boolean;
  limitType?: string;
  periodType?: string;
  usageLimit?: number;
}

export interface CreateManagedAgentParamNetwork {
  accessInternet?: CreateManagedAgentParamNetworkAccessInternet;
  accessVpc?: CreateManagedAgentParamNetworkAccessVpc;
}

export interface CreateManagedAgentParamNetworkAccessInternet {
  enabled?: boolean;
}

export interface CreateManagedAgentParamNetworkAccessVpc {
  enabled?: boolean;
}

export interface CreateManagedAgentParamOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface CreateManagedAgentParamPromptVariables {
  defaultValue?: string;
  description?: string;
  name?: string;
}

export interface CreateManagedAgentParamRuntime {
  compute?: CreateManagedAgentParamRuntimeCompute;
  hpa?: CreateManagedAgentParamRuntimeHpa;
  sessionPolicy?: CreateManagedAgentParamRuntimeSessionPolicy;
}

export interface CreateManagedAgentParamRuntimeCompute {
  computeClass?: string;
}

export interface CreateManagedAgentParamRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface CreateManagedAgentParamRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}

export interface CreateManagedAgentParamSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateManagedAgentParamSkillsVersionSelector;
}

export interface CreateManagedAgentParamSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateManagedAgentParamSubAgents {
  instruction?: string;
  name?: string;
  skills?: Array<CreateManagedAgentParamSubAgentsSkills>;
}

export interface CreateManagedAgentParamSubAgentsSkills {
  name?: string;
  version?: string;
}

export interface CreateManagedAgentParamTemplate {
  aiRegistry?: CreateManagedAgentParamTemplateAiRegistry;
}

export interface CreateManagedAgentParamTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface CreateManagedAgentParamTools {
  name?: string;
  type?: string;
}
