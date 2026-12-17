// Generated from AgentCore UpdateCustomAgentResponseBody.UpdateCustomAgentResponseBodyData. Do not edit manually.

export interface UpdateCustomAgentResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  agenticFsMounts?: Array<UpdateCustomAgentResultAgenticFsMounts>;
  artifact?: UpdateCustomAgentResultArtifact;
  codePackageInfo?: UpdateCustomAgentResultCodePackageInfo;
  createMode?: string;
  createdAt?: string;
  currentImage?: UpdateCustomAgentResultCurrentImage;
  customImage?: UpdateCustomAgentResultCustomImage;
  deployType?: string;
  description?: string;
  effectiveSpecVersion?: number;
  environment?: UpdateCustomAgentResultEnvironment;
  healthCheck?: UpdateCustomAgentResultHealthCheck;
  imageCacheId?: string;
  imageCachePreparation?: UpdateCustomAgentResultImageCachePreparation;
  imagePreparation?: UpdateCustomAgentResultImagePreparation;
  latestExecutionError?: UpdateCustomAgentResultLatestExecutionError;
  latestSpecVersion?: number;
  latestVersionStatus?: string;
  logging?: UpdateCustomAgentResultLogging;
  name?: string;
  network?: UpdateCustomAgentResultNetwork;
  observability?: UpdateCustomAgentResultObservability;
  ossMounts?: Array<UpdateCustomAgentResultOssMounts>;
  protocol?: Array<UpdateCustomAgentResultProtocol>;
  regionId?: string;
  roleArn?: string;
  runtime?: UpdateCustomAgentResultRuntime;
  sandboxPhaseCounts?: Record<string, number>;
  status?: string;
  updatedAt?: string;
  useImageCache?: boolean;
  workspaceId?: string;
}

export interface UpdateCustomAgentResultAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface UpdateCustomAgentResultArtifact {
  code?: UpdateCustomAgentResultArtifactCode;
  container?: UpdateCustomAgentResultArtifactContainer;
  port?: number;
}

export interface UpdateCustomAgentResultArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface UpdateCustomAgentResultArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface UpdateCustomAgentResultCodePackageInfo {
  crc64?: string;
  etag?: string;
  fileName?: string;
  fileSize?: number;
  format?: string;
}

export interface UpdateCustomAgentResultCurrentImage {
  image?: string;
  instanceId?: string;
  namespace?: string;
  pullNetwork?: UpdateCustomAgentResultCurrentImagePullNetwork;
  repo?: string;
  skipTlsVerify?: boolean;
  sourceType?: string;
  tag?: string;
  username?: string;
}

export interface UpdateCustomAgentResultCurrentImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface UpdateCustomAgentResultCustomImage {
  image?: string;
  pullNetwork?: UpdateCustomAgentResultCustomImagePullNetwork;
  skipTlsVerify?: boolean;
  username?: string;
}

export interface UpdateCustomAgentResultCustomImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface UpdateCustomAgentResultEnvironment {
  variables?: Array<UpdateCustomAgentResultEnvironmentVariables>;
}

export interface UpdateCustomAgentResultEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface UpdateCustomAgentResultHealthCheck {
  healthyThreshold?: number;
  intervalSeconds?: number;
  path?: string;
  port?: number;
  timeoutSeconds?: number;
  unhealthyThreshold?: number;
}

export interface UpdateCustomAgentResultImageCachePreparation {
  imageId?: string;
  statusAtAcceptance?: string;
  submissionStatus?: string;
}

export interface UpdateCustomAgentResultImagePreparation {
  phase?: string;
  preparationId?: string;
}

export interface UpdateCustomAgentResultLatestExecutionError {
  code?: string;
  message?: string;
  retryable?: boolean;
}

export interface UpdateCustomAgentResultLogging {
  sls?: UpdateCustomAgentResultLoggingSls;
}

export interface UpdateCustomAgentResultLoggingSls {
  logstore?: string;
  project?: string;
}

export interface UpdateCustomAgentResultNetwork {
  accessInternet?: UpdateCustomAgentResultNetworkAccessInternet;
  accessVpc?: UpdateCustomAgentResultNetworkAccessVpc;
}

export interface UpdateCustomAgentResultNetworkAccessInternet {
  enabled?: boolean;
}

export interface UpdateCustomAgentResultNetworkAccessVpc {
  enabled?: boolean;
}

export interface UpdateCustomAgentResultObservability {
  enabled?: boolean;
}

export interface UpdateCustomAgentResultOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface UpdateCustomAgentResultProtocol {
  headers?: Record<string, string>;
  paths?: Array<UpdateCustomAgentResultProtocolPaths>;
  type?: string;
}

export interface UpdateCustomAgentResultProtocolPaths {
  description?: string;
  name?: string;
}

export interface UpdateCustomAgentResultRuntime {
  compute?: UpdateCustomAgentResultRuntimeCompute;
  hpa?: UpdateCustomAgentResultRuntimeHpa;
  sessionPolicy?: UpdateCustomAgentResultRuntimeSessionPolicy;
}

export interface UpdateCustomAgentResultRuntimeCompute {
  computeClass?: string;
}

export interface UpdateCustomAgentResultRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface UpdateCustomAgentResultRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}
