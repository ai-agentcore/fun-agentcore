// Generated from AgentCore CreateManagedAgentResponseBody.CreateManagedAgentResponseBodyData. Do not edit manually.

export interface CreateManagedAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<CreateManagedAgentResultAgenticFsMounts>;
  configuredSkills?: Array<CreateManagedAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  environment?: CreateManagedAgentResultEnvironment;
  harness?: CreateManagedAgentResultHarness;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: CreateManagedAgentResultModel;
  name?: string;
  network?: CreateManagedAgentResultNetwork;
  ossMounts?: Array<CreateManagedAgentResultOssMounts>;
  promptVariables?: Array<CreateManagedAgentResultPromptVariables>;
  regionId?: string;
  runtime?: CreateManagedAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  skills?: Array<CreateManagedAgentResultSkills>;
  status?: string;
  subAgents?: Array<CreateManagedAgentResultSubAgents>;
  template?: CreateManagedAgentResultTemplate;
  tools?: Array<CreateManagedAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CreateManagedAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface CreateManagedAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateManagedAgentResultConfiguredSkillsVersionSelector;
}

export interface CreateManagedAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateManagedAgentResultEnvironment {
  credentialReferences?: Array<CreateManagedAgentResultEnvironmentCredentialReferences>;
  variables?: Array<CreateManagedAgentResultEnvironmentVariables>;
}

export interface CreateManagedAgentResultEnvironmentCredentialReferences {
  credentialId?: string;
}

export interface CreateManagedAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface CreateManagedAgentResultHarness {
  configuration?: CreateManagedAgentResultHarnessConfiguration;
  type?: string;
}

export interface CreateManagedAgentResultHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}

export interface CreateManagedAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: CreateManagedAgentResultModelQuota;
}

export interface CreateManagedAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface CreateManagedAgentResultNetwork {
  accessInternet?: CreateManagedAgentResultNetworkAccessInternet;
  accessVpc?: CreateManagedAgentResultNetworkAccessVpc;
}

export interface CreateManagedAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface CreateManagedAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface CreateManagedAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface CreateManagedAgentResultPromptVariables {
  defaultValue?: string;
  description?: string;
  name?: string;
}

export interface CreateManagedAgentResultRuntime {
  compute?: CreateManagedAgentResultRuntimeCompute;
  hpa?: CreateManagedAgentResultRuntimeHpa;
  sessionPolicy?: CreateManagedAgentResultRuntimeSessionPolicy;
}

export interface CreateManagedAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface CreateManagedAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface CreateManagedAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}

export interface CreateManagedAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: CreateManagedAgentResultSkillsVersionSelector;
}

export interface CreateManagedAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface CreateManagedAgentResultSubAgents {
  instruction?: string;
  name?: string;
  skills?: Array<CreateManagedAgentResultSubAgentsSkills>;
}

export interface CreateManagedAgentResultSubAgentsSkills {
  name?: string;
  version?: string;
}

export interface CreateManagedAgentResultTemplate {
  aiRegistry?: CreateManagedAgentResultTemplateAiRegistry;
}

export interface CreateManagedAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface CreateManagedAgentResultTools {
  name?: string;
  type?: string;
}
