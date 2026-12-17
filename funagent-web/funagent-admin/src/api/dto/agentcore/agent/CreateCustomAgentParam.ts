// Generated from AgentCore CreateCustomAgentRequest.CreateCustomAgentRequestBody. Do not edit manually.

export interface CreateCustomAgentParam {
  accessMode?: string;
  accessScope?: string;
  agenticFsMounts?: Array<CreateCustomAgentParamAgenticFsMounts>;
  artifact?: CreateCustomAgentParamArtifact;
  customImage?: CreateCustomAgentParamCustomImage;
  description?: string;
  environment?: CreateCustomAgentParamEnvironment;
  healthCheck?: CreateCustomAgentParamHealthCheck;
  logging?: CreateCustomAgentParamLogging;
  name?: string;
  network?: CreateCustomAgentParamNetwork;
  observability?: CreateCustomAgentParamObservability;
  ossMounts?: Array<CreateCustomAgentParamOssMounts>;
  protocol?: Array<CreateCustomAgentParamProtocol>;
  roleArn?: string;
  runtime?: CreateCustomAgentParamRuntime;
  useImageCache?: boolean;
}

export interface CreateCustomAgentParamAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface CreateCustomAgentParamArtifact {
  code?: CreateCustomAgentParamArtifactCode;
  container?: CreateCustomAgentParamArtifactContainer;
  port?: number;
}

export interface CreateCustomAgentParamArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface CreateCustomAgentParamArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface CreateCustomAgentParamCustomImage {
  image?: string;
  password?: string;
  pullNetwork?: CreateCustomAgentParamCustomImagePullNetwork;
  skipTlsVerify?: boolean;
  username?: string;
}

export interface CreateCustomAgentParamCustomImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface CreateCustomAgentParamEnvironment {
  variables?: Array<CreateCustomAgentParamEnvironmentVariables>;
}

export interface CreateCustomAgentParamEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface CreateCustomAgentParamHealthCheck {
  healthyThreshold?: number;
  intervalSeconds?: number;
  path?: string;
  port?: number;
  timeoutSeconds?: number;
  unhealthyThreshold?: number;
}

export interface CreateCustomAgentParamLogging {
  sls?: CreateCustomAgentParamLoggingSls;
}

export interface CreateCustomAgentParamLoggingSls {
  logstore?: string;
  project?: string;
}

export interface CreateCustomAgentParamNetwork {
  accessInternet?: CreateCustomAgentParamNetworkAccessInternet;
  accessVpc?: CreateCustomAgentParamNetworkAccessVpc;
}

export interface CreateCustomAgentParamNetworkAccessInternet {
  enabled?: boolean;
}

export interface CreateCustomAgentParamNetworkAccessVpc {
  enabled?: boolean;
}

export interface CreateCustomAgentParamObservability {
  enabled?: boolean;
}

export interface CreateCustomAgentParamOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface CreateCustomAgentParamProtocol {
  headers?: Record<string, string>;
  paths?: Array<CreateCustomAgentParamProtocolPaths>;
  type?: string;
}

export interface CreateCustomAgentParamProtocolPaths {
  description?: string;
  name?: string;
}

export interface CreateCustomAgentParamRuntime {
  compute?: CreateCustomAgentParamRuntimeCompute;
  hpa?: CreateCustomAgentParamRuntimeHpa;
  sessionPolicy?: CreateCustomAgentParamRuntimeSessionPolicy;
}

export interface CreateCustomAgentParamRuntimeCompute {
  computeClass?: string;
}

export interface CreateCustomAgentParamRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface CreateCustomAgentParamRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}
