// Generated from AgentCore UpdateManagedAgentResponseBody.UpdateManagedAgentResponseBodyData. Do not edit manually.

export interface UpdateManagedAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<UpdateManagedAgentResultAgenticFsMounts>;
  configuredSkills?: Array<UpdateManagedAgentResultConfiguredSkills>;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  environment?: UpdateManagedAgentResultEnvironment;
  harness?: UpdateManagedAgentResultHarness;
  instruction?: string;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  model?: UpdateManagedAgentResultModel;
  name?: string;
  network?: UpdateManagedAgentResultNetwork;
  ossMounts?: Array<UpdateManagedAgentResultOssMounts>;
  promptVariables?: Array<UpdateManagedAgentResultPromptVariables>;
  regionId?: string;
  runtime?: UpdateManagedAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  skills?: Array<UpdateManagedAgentResultSkills>;
  status?: string;
  subAgents?: Array<UpdateManagedAgentResultSubAgents>;
  template?: UpdateManagedAgentResultTemplate;
  tools?: Array<UpdateManagedAgentResultTools>;
  updatedAt?: string;
  workspaceId?: string;
}

export interface UpdateManagedAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface UpdateManagedAgentResultConfiguredSkills {
  name?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateManagedAgentResultConfiguredSkillsVersionSelector;
}

export interface UpdateManagedAgentResultConfiguredSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateManagedAgentResultEnvironment {
  credentialReferences?: Array<UpdateManagedAgentResultEnvironmentCredentialReferences>;
  variables?: Array<UpdateManagedAgentResultEnvironmentVariables>;
}

export interface UpdateManagedAgentResultEnvironmentCredentialReferences {
  credentialId?: string;
}

export interface UpdateManagedAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface UpdateManagedAgentResultHarness {
  configuration?: UpdateManagedAgentResultHarnessConfiguration;
  type?: string;
}

export interface UpdateManagedAgentResultHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}

export interface UpdateManagedAgentResultModel {
  modelConnectionId?: string;
  modelName?: string;
  quota?: UpdateManagedAgentResultModelQuota;
}

export interface UpdateManagedAgentResultModelQuota {
  enabled?: boolean;
  limitType?: string;
  overLimit?: boolean;
  periodType?: string;
  ruleStatus?: string;
  usageLimit?: number;
  usedAmount?: number;
}

export interface UpdateManagedAgentResultNetwork {
  accessInternet?: UpdateManagedAgentResultNetworkAccessInternet;
  accessVpc?: UpdateManagedAgentResultNetworkAccessVpc;
}

export interface UpdateManagedAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface UpdateManagedAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface UpdateManagedAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface UpdateManagedAgentResultPromptVariables {
  defaultValue?: string;
  description?: string;
  name?: string;
}

export interface UpdateManagedAgentResultRuntime {
  compute?: UpdateManagedAgentResultRuntimeCompute;
  hpa?: UpdateManagedAgentResultRuntimeHpa;
  sessionPolicy?: UpdateManagedAgentResultRuntimeSessionPolicy;
}

export interface UpdateManagedAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface UpdateManagedAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface UpdateManagedAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}

export interface UpdateManagedAgentResultSkills {
  appliedVersion?: string;
  fromTemplate?: boolean;
  name?: string;
  resolvedVersion?: string;
  sourceType?: string;
  version?: string;
  versionSelector?: UpdateManagedAgentResultSkillsVersionSelector;
}

export interface UpdateManagedAgentResultSkillsVersionSelector {
  type?: string;
  value?: string;
}

export interface UpdateManagedAgentResultSubAgents {
  instruction?: string;
  name?: string;
  skills?: Array<UpdateManagedAgentResultSubAgentsSkills>;
}

export interface UpdateManagedAgentResultSubAgentsSkills {
  name?: string;
  version?: string;
}

export interface UpdateManagedAgentResultTemplate {
  aiRegistry?: UpdateManagedAgentResultTemplateAiRegistry;
}

export interface UpdateManagedAgentResultTemplateAiRegistry {
  name?: string;
  version?: string;
}

export interface UpdateManagedAgentResultTools {
  name?: string;
  type?: string;
}
