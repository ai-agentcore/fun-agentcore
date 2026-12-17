// Generated from AgentCore InstallMcpMarketItemRequest.InstallMcpMarketItemRequestBody. Do not edit manually.

export interface InstallMcpMarketItemParam {
  addresses?: Array<string>;
  auth?: InstallMcpMarketItemParamAuth;
  customTags?: Array<string>;
  deploymentConfig?: InstallMcpMarketItemParamDeploymentConfig;
  description?: string;
  name?: string;
  protocol?: string;
  swaggerConfig?: string;
  type?: string;
}

export interface InstallMcpMarketItemParamAuth {
  directProxy?: InstallMcpMarketItemParamAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<InstallMcpMarketItemParamAuthHttpToMcp>;
}

export interface InstallMcpMarketItemParamAuthDirectProxy {
  name?: string;
  value?: string;
}

export interface InstallMcpMarketItemParamAuthHttpToMcp {
  credential?: string;
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfig {
  accessControl?: InstallMcpMarketItemParamDeploymentConfigAccessControl;
  agentIdentityConfiguration?: InstallMcpMarketItemParamDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: InstallMcpMarketItemParamDeploymentConfigCodeConfiguration;
  containerConfiguration?: InstallMcpMarketItemParamDeploymentConfigContainerConfiguration;
  hookConfiguration?: InstallMcpMarketItemParamDeploymentConfigHookConfiguration;
  logConfiguration?: InstallMcpMarketItemParamDeploymentConfigLogConfiguration;
  mcpConfiguration?: InstallMcpMarketItemParamDeploymentConfigMcpConfiguration;
  nasConfiguration?: InstallMcpMarketItemParamDeploymentConfigNasConfiguration;
  networkConfiguration?: InstallMcpMarketItemParamDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: InstallMcpMarketItemParamDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: InstallMcpMarketItemParamDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: InstallMcpMarketItemParamDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: InstallMcpMarketItemParamDeploymentConfigRuntimeConfiguration;
}

export interface InstallMcpMarketItemParamDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface InstallMcpMarketItemParamDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  codePackageUrl?: string;
  command?: Array<string>;
  language?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigHookConfiguration {
  hooks?: Array<InstallMcpMarketItemParamDeploymentConfigHookConfigurationHooks>;
}

export interface InstallMcpMarketItemParamDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface InstallMcpMarketItemParamDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<InstallMcpMarketItemParamDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface InstallMcpMarketItemParamDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<InstallMcpMarketItemParamDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface InstallMcpMarketItemParamDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface InstallMcpMarketItemParamDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface InstallMcpMarketItemParamDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface InstallMcpMarketItemParamDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}
