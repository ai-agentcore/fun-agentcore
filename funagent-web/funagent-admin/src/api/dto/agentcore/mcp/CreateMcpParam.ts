// Generated from AgentCore CreateMcpRequest.CreateMcpRequestBody. Do not edit manually.

export interface CreateMcpParam {
  addresses?: Array<string>;
  auth?: CreateMcpParamAuth;
  customTags?: Array<string>;
  deploymentConfig?: CreateMcpParamDeploymentConfig;
  description?: string;
  name?: string;
  permissionMode?: string;
  protocol?: string;
  swaggerConfig?: string;
  type?: string;
}

export interface CreateMcpParamAuth {
  codePackage?: CreateMcpParamAuthCodePackage;
  directProxy?: CreateMcpParamAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<CreateMcpParamAuthHttpToMcp>;
}

export interface CreateMcpParamAuthCodePackage {
  apiKey?: string;
  headerName?: string;
}

export interface CreateMcpParamAuthDirectProxy {
  name?: string;
  value?: string;
}

export interface CreateMcpParamAuthHttpToMcp {
  credential?: string;
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface CreateMcpParamDeploymentConfig {
  accessControl?: CreateMcpParamDeploymentConfigAccessControl;
  agentIdentityConfiguration?: CreateMcpParamDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: CreateMcpParamDeploymentConfigCodeConfiguration;
  containerConfiguration?: CreateMcpParamDeploymentConfigContainerConfiguration;
  hookConfiguration?: CreateMcpParamDeploymentConfigHookConfiguration;
  logConfiguration?: CreateMcpParamDeploymentConfigLogConfiguration;
  mcpConfiguration?: CreateMcpParamDeploymentConfigMcpConfiguration;
  nasConfiguration?: CreateMcpParamDeploymentConfigNasConfiguration;
  networkConfiguration?: CreateMcpParamDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: CreateMcpParamDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: CreateMcpParamDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: CreateMcpParamDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: CreateMcpParamDeploymentConfigRuntimeConfiguration;
}

export interface CreateMcpParamDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface CreateMcpParamDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface CreateMcpParamDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  codePackageUrl?: string;
  command?: Array<string>;
  language?: string;
}

export interface CreateMcpParamDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface CreateMcpParamDeploymentConfigHookConfiguration {
  hooks?: Array<CreateMcpParamDeploymentConfigHookConfigurationHooks>;
}

export interface CreateMcpParamDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface CreateMcpParamDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface CreateMcpParamDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface CreateMcpParamDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<CreateMcpParamDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface CreateMcpParamDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface CreateMcpParamDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface CreateMcpParamDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<CreateMcpParamDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface CreateMcpParamDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface CreateMcpParamDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface CreateMcpParamDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface CreateMcpParamDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}
