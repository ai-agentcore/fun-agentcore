// Generated from AgentCore GetManagedAgentResponseBody.GetManagedAgentResponseBodyData. Do not edit manually.

export interface ManagedAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<ManagedAgentResultAgenticFsMounts>;
  configuredSkills?: Array<ManagedAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  environment?: ManagedAgentResultEnvironment;
  harness?: ManagedAgentResultHarness;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: ManagedAgentResultModel;
  name?: string;
  network?: ManagedAgentResultNetwork;
  ossMounts?: Array<ManagedAgentResultOssMounts>;
  promptVariables?: Array<ManagedAgentResultPromptVariables>;
  regionId?: string;
  runtime?: ManagedAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  skills?: Array<ManagedAgentResultSkills>;
  status?: string;
  subAgents?: Array<ManagedAgentResultSubAgents>;
  template?: ManagedAgentResultTemplate;
  tools?: Array<ManagedAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ManagedAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface ManagedAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: ManagedAgentResultConfiguredSkillsVersionSelector;
}

export interface ManagedAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface ManagedAgentResultEnvironment {
  credentialReferences?: Array<ManagedAgentResultEnvironmentCredentialReferences>;
  variables?: Array<ManagedAgentResultEnvironmentVariables>;
}

export interface ManagedAgentResultEnvironmentCredentialReferences {
  credentialId?: string;
}

export interface ManagedAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface ManagedAgentResultHarness {
  configuration?: ManagedAgentResultHarnessConfiguration;
  type?: string;
}

export interface ManagedAgentResultHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}

export interface ManagedAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: ManagedAgentResultModelQuota;
}

export interface ManagedAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface ManagedAgentResultNetwork {
  accessInternet?: ManagedAgentResultNetworkAccessInternet;
  accessVpc?: ManagedAgentResultNetworkAccessVpc;
}

export interface ManagedAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface ManagedAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface ManagedAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface ManagedAgentResultPromptVariables {
  defaultValue?: string;
  description?: string;
  name?: string;
}

export interface ManagedAgentResultRuntime {
  compute?: ManagedAgentResultRuntimeCompute;
  hpa?: ManagedAgentResultRuntimeHpa;
  sessionPolicy?: ManagedAgentResultRuntimeSessionPolicy;
}

export interface ManagedAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface ManagedAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface ManagedAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}

export interface ManagedAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: ManagedAgentResultSkillsVersionSelector;
}

export interface ManagedAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface ManagedAgentResultSubAgents {
  instruction?: string;
  name?: string;
  skills?: Array<ManagedAgentResultSubAgentsSkills>;
}

export interface ManagedAgentResultSubAgentsSkills {
  name?: string;
  version?: string;
}

export interface ManagedAgentResultTemplate {
  aiRegistry?: ManagedAgentResultTemplateAiRegistry;
}

export interface ManagedAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface ManagedAgentResultTools {
  name?: string;
  type?: string;
}
