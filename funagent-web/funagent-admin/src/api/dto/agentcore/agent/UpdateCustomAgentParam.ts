// Generated from AgentCore UpdateCustomAgentRequest.UpdateCustomAgentRequestBody. Do not edit manually.

export interface UpdateCustomAgentParam {
  accessMode?: string;
  accessScope?: string;
  agenticFsMounts?: Array<UpdateCustomAgentParamAgenticFsMounts>;
  artifact?: UpdateCustomAgentParamArtifact;
  customImage?: UpdateCustomAgentParamCustomImage;
  description?: string;
  environment?: UpdateCustomAgentParamEnvironment;
  healthCheck?: UpdateCustomAgentParamHealthCheck;
  logging?: UpdateCustomAgentParamLogging;
  name?: string;
  network?: UpdateCustomAgentParamNetwork;
  observability?: UpdateCustomAgentParamObservability;
  ossMounts?: Array<UpdateCustomAgentParamOssMounts>;
  protocol?: Array<UpdateCustomAgentParamProtocol>;
  roleArn?: string;
  runtime?: UpdateCustomAgentParamRuntime;
  useImageCache?: boolean;
}

export interface UpdateCustomAgentParamAgenticFsMounts {
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
  server?: string;
}

export interface UpdateCustomAgentParamArtifact {
  code?: UpdateCustomAgentParamArtifactCode;
  container?: UpdateCustomAgentParamArtifactContainer;
  port?: number;
}

export interface UpdateCustomAgentParamArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface UpdateCustomAgentParamArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface UpdateCustomAgentParamCustomImage {
  image?: string;
  password?: string;
  pullNetwork?: UpdateCustomAgentParamCustomImagePullNetwork;
  skipTlsVerify?: boolean;
  username?: string;
}

export interface UpdateCustomAgentParamCustomImagePullNetwork {
  securityGroupId?: string;
  type?: string;
  vSwitchId?: string;
  vpcId?: string;
}

export interface UpdateCustomAgentParamEnvironment {
  variables?: Array<UpdateCustomAgentParamEnvironmentVariables>;
}

export interface UpdateCustomAgentParamEnvironmentVariables {
  name?: string;
  value?: string;
}

export interface UpdateCustomAgentParamHealthCheck {
  healthyThreshold?: number;
  intervalSeconds?: number;
  path?: string;
  port?: number;
  timeoutSeconds?: number;
  unhealthyThreshold?: number;
}

export interface UpdateCustomAgentParamLogging {
  sls?: UpdateCustomAgentParamLoggingSls;
}

export interface UpdateCustomAgentParamLoggingSls {
  logstore?: string;
  project?: string;
}

export interface UpdateCustomAgentParamNetwork {
  accessInternet?: UpdateCustomAgentParamNetworkAccessInternet;
  accessVpc?: UpdateCustomAgentParamNetworkAccessVpc;
}

export interface UpdateCustomAgentParamNetworkAccessInternet {
  enabled?: boolean;
}

export interface UpdateCustomAgentParamNetworkAccessVpc {
  enabled?: boolean;
}

export interface UpdateCustomAgentParamObservability {
  enabled?: boolean;
}

export interface UpdateCustomAgentParamOssMounts {
  bucketName?: string;
  mountPath?: string;
  path?: string;
  readOnly?: boolean;
}

export interface UpdateCustomAgentParamProtocol {
  headers?: Record<string, string>;
  paths?: Array<UpdateCustomAgentParamProtocolPaths>;
  type?: string;
}

export interface UpdateCustomAgentParamProtocolPaths {
  description?: string;
  name?: string;
}

export interface UpdateCustomAgentParamRuntime {
  compute?: UpdateCustomAgentParamRuntimeCompute;
  hpa?: UpdateCustomAgentParamRuntimeHpa;
  sessionPolicy?: UpdateCustomAgentParamRuntimeSessionPolicy;
}

export interface UpdateCustomAgentParamRuntimeCompute {
  computeClass?: string;
}

export interface UpdateCustomAgentParamRuntimeHpa {
  enabled?: boolean;
  maxConcurrentSessionsPerSandbox?: number;
  maxSandboxCount?: number;
  minSandboxCount?: number;
  sessionTtlSeconds?: number;
}

export interface UpdateCustomAgentParamRuntimeSessionPolicy {
  headerName?: string;
  type?: string;
}
