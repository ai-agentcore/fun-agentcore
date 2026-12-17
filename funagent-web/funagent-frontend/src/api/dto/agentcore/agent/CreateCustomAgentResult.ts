// Generated from AgentCore CreateCustomAgentResponseBody.CreateCustomAgentResponseBodyData. Do not edit manually.

export interface CreateCustomAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<CreateCustomAgentResultAgenticFsMounts>;
  artifact?: CreateCustomAgentResultArtifact;
  codePackageInfo?: CreateCustomAgentResultCodePackageInfo;
  createMode?: string;
  createdAt?: string;
  currentImage?: CreateCustomAgentResultCurrentImage;
  customImage?: CreateCustomAgentResultCustomImage;
  deployType?: string;
  description?: string;
  effectiveSpecVersion?: number;
  environment?: CreateCustomAgentResultEnvironment;
  healthCheck?: CreateCustomAgentResultHealthCheck;
  imageCacheId?: string;
  imageCachePreparation?: CreateCustomAgentResultImageCachePreparation;
  imagePreparation?: CreateCustomAgentResultImagePreparation;
  latestExecutionError?: CreateCustomAgentResultLatestExecutionError;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  logging?: CreateCustomAgentResultLogging;
  name?: string;
  network?: CreateCustomAgentResultNetwork;
  observability?: CreateCustomAgentResultObservability;
  ossMounts?: Array<CreateCustomAgentResultOssMounts>;
  protocol?: Array<CreateCustomAgentResultProtocol>;
  regionId?: string;
  roleArn?: string;
  runtime?: CreateCustomAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  status?: string;
  updatedAt?: string;
  useImageCache?: boolean;
  workspaceId?: string;
}

export interface CreateCustomAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface CreateCustomAgentResultArtifact {
  code?: CreateCustomAgentResultArtifactCode;
  container?: CreateCustomAgentResultArtifactContainer;
  port?: number;
}

export interface CreateCustomAgentResultArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface CreateCustomAgentResultArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface CreateCustomAgentResultCodePackageInfo {
  crc64?: string;
  etag?: string;
  fileName?: string;
  fileSize?: number;
  format?: string;
}

export interface CreateCustomAgentResultCurrentImage {
  image?: string;
  instanceId?: string;
  namespace?: string;
  pullNetwork?: CreateCustomAgentResultCurrentImagePullNetwork;
  repo?: string;
  skipTlsVerify?: boolean;
  sourceType?: string;
  tag?: string;
  username?: string;
}

export interface CreateCustomAgentResultCurrentImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface CreateCustomAgentResultCustomImage {
  image?: string;
  pullNetwork?: CreateCustomAgentResultCustomImagePullNetwork;
  skipTlsVerify?: boolean;
  username?: string;
}

export interface CreateCustomAgentResultCustomImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface CreateCustomAgentResultEnvironment {
  variables?: Array<CreateCustomAgentResultEnvironmentVariables>;
}

export interface CreateCustomAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface CreateCustomAgentResultHealthCheck {
  healthyThreshold?: number;
  intervalSeconds?: number;
  path?: string;
  port?: number;
  timeoutSeconds?: number;
  unhealthyThreshold?: number;
}

export interface CreateCustomAgentResultImageCachePreparation {
  imageId?: string;
  statusAtAcceptance?: string;
  submissionStatus?: string;
}

export interface CreateCustomAgentResultImagePreparation {
  phase?: string;
  preparationId?: string;
}

export interface CreateCustomAgentResultLatestExecutionError {
  code?: string;
  message?: string;
  retryable?: boolean;
}

export interface CreateCustomAgentResultLogging {
  sls?: CreateCustomAgentResultLoggingSls;
}

export interface CreateCustomAgentResultLoggingSls {
  logstore?: string;
  project?: string;
}

export interface CreateCustomAgentResultNetwork {
  accessInternet?: CreateCustomAgentResultNetworkAccessInternet;
  accessVpc?: CreateCustomAgentResultNetworkAccessVpc;
}

export interface CreateCustomAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface CreateCustomAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface CreateCustomAgentResultObservability {
  enabled?: boolean;
}

export interface CreateCustomAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface CreateCustomAgentResultProtocol {
  headers?: Record<string, string>;
  paths?: Array<CreateCustomAgentResultProtocolPaths>;
  type?: string;
}

export interface CreateCustomAgentResultProtocolPaths {
  description?: string;
  name?: string;
}

export interface CreateCustomAgentResultRuntime {
  compute?: CreateCustomAgentResultRuntimeCompute;
  hpa?: CreateCustomAgentResultRuntimeHpa;
  sessionPolicy?: CreateCustomAgentResultRuntimeSessionPolicy;
}

export interface CreateCustomAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface CreateCustomAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface CreateCustomAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}
