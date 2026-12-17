// Generated from AgentCore GetCustomAgentResponseBody.GetCustomAgentResponseBodyData. Do not edit manually.

export interface CustomAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<CustomAgentResultAgenticFsMounts>;
  artifact?: CustomAgentResultArtifact;
  codePackageInfo?: CustomAgentResultCodePackageInfo;
  createMode?: string;
  createdAt?: string;
  currentImage?: CustomAgentResultCurrentImage;
  customImage?: CustomAgentResultCustomImage;
  deployType?: string;
  description?: string;
  effectiveSpecVersion?: number;
  environment?: CustomAgentResultEnvironment;
  healthCheck?: CustomAgentResultHealthCheck;
  imageCacheId?: string;
  imagePreparation?: CustomAgentResultImagePreparation;
  latestExecutionError?: CustomAgentResultLatestExecutionError;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  logging?: CustomAgentResultLogging;
  name?: string;
  network?: CustomAgentResultNetwork;
  observability?: CustomAgentResultObservability;
  ossMounts?: Array<CustomAgentResultOssMounts>;
  protocol?: Array<CustomAgentResultProtocol>;
  regionId?: string;
  roleArn?: string;
  runtime?: CustomAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  status?: string;
  updatedAt?: string;
  useImageCache?: boolean;
  workspaceId?: string;
}

export interface CustomAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface CustomAgentResultArtifact {
  code?: CustomAgentResultArtifactCode;
  container?: CustomAgentResultArtifactContainer;
  port?: number;
}

export interface CustomAgentResultArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface CustomAgentResultArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface CustomAgentResultCodePackageInfo {
  crc64?: string;
  etag?: string;
  fileName?: string;
  fileSize?: number;
  format?: string;
}

export interface CustomAgentResultCurrentImage {
  image?: string;
  instanceId?: string;
  namespace?: string;
  pullNetwork?: CustomAgentResultCurrentImagePullNetwork;
  repo?: string;
  skipTlsVerify?: boolean;
  sourceType?: string;
  tag?: string;
  username?: string;
}

export interface CustomAgentResultCurrentImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface CustomAgentResultCustomImage {
  image?: string;
  pullNetwork?: CustomAgentResultCustomImagePullNetwork;
  skipTlsVerify?: boolean;
  username?: string;
}

export interface CustomAgentResultCustomImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface CustomAgentResultEnvironment {
  variables?: Array<CustomAgentResultEnvironmentVariables>;
}

export interface CustomAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface CustomAgentResultHealthCheck {
  healthyThreshold?: number;
  intervalSeconds?: number;
  path?: string;
  port?: number;
  timeoutSeconds?: number;
  unhealthyThreshold?: number;
}

export interface CustomAgentResultImagePreparation {
  phase?: string;
  preparationId?: string;
}

export interface CustomAgentResultLatestExecutionError {
  code?: string;
  message?: string;
  retryable?: boolean;
}

export interface CustomAgentResultLogging {
  sls?: CustomAgentResultLoggingSls;
}

export interface CustomAgentResultLoggingSls {
  logstore?: string;
  project?: string;
}

export interface CustomAgentResultNetwork {
  accessInternet?: CustomAgentResultNetworkAccessInternet;
  accessVpc?: CustomAgentResultNetworkAccessVpc;
}

export interface CustomAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface CustomAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface CustomAgentResultObservability {
  enabled?: boolean;
}

export interface CustomAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface CustomAgentResultProtocol {
  headers?: Record<string, string>;
  paths?: Array<CustomAgentResultProtocolPaths>;
  type?: string;
}

export interface CustomAgentResultProtocolPaths {
  description?: string;
  name?: string;
}

export interface CustomAgentResultRuntime {
  compute?: CustomAgentResultRuntimeCompute;
  hpa?: CustomAgentResultRuntimeHpa;
  sessionPolicy?: CustomAgentResultRuntimeSessionPolicy;
}

export interface CustomAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface CustomAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface CustomAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}
