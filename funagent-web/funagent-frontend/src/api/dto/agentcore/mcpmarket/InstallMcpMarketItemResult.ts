// Generated from AgentCore InstallMcpMarketItemResponseBody.InstallMcpMarketItemResponseBodyData. Do not edit manually.

export interface InstallMcpMarketItemResult {
  addresses?: Array<string>;
  customTags?: Array<string>;
  deploymentConfig?: InstallMcpMarketItemResultDeploymentConfig;
  description?: string;
  endpoint?: string;
  functionName?: string;
  marketSource?: InstallMcpMarketItemResultMarketSource;
  mcpServerId?: string;
  name?: string;
  officialTag?: string;
  protocol?: string;
  status?: string;
  statusReason?: string;
  template?: InstallMcpMarketItemResultTemplate;
  type?: string;
  usageActive?: boolean;
}

export interface InstallMcpMarketItemResultDeploymentConfig {
  accessControl?: InstallMcpMarketItemResultDeploymentConfigAccessControl;
  agentIdentityConfiguration?: InstallMcpMarketItemResultDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: InstallMcpMarketItemResultDeploymentConfigCodeConfiguration;
  containerConfiguration?: InstallMcpMarketItemResultDeploymentConfigContainerConfiguration;
  hookConfiguration?: InstallMcpMarketItemResultDeploymentConfigHookConfiguration;
  logConfiguration?: InstallMcpMarketItemResultDeploymentConfigLogConfiguration;
  mcpConfiguration?: InstallMcpMarketItemResultDeploymentConfigMcpConfiguration;
  nasConfiguration?: InstallMcpMarketItemResultDeploymentConfigNasConfiguration;
  networkConfiguration?: InstallMcpMarketItemResultDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: InstallMcpMarketItemResultDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: InstallMcpMarketItemResultDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: InstallMcpMarketItemResultDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: InstallMcpMarketItemResultDeploymentConfigRuntimeConfiguration;
}

export interface InstallMcpMarketItemResultDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface InstallMcpMarketItemResultDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  command?: Array<string>;
  language?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigHookConfiguration {
  hooks?: Array<InstallMcpMarketItemResultDeploymentConfigHookConfigurationHooks>;
}

export interface InstallMcpMarketItemResultDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface InstallMcpMarketItemResultDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<InstallMcpMarketItemResultDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface InstallMcpMarketItemResultDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<InstallMcpMarketItemResultDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface InstallMcpMarketItemResultDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface InstallMcpMarketItemResultDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface InstallMcpMarketItemResultDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface InstallMcpMarketItemResultDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}

export interface InstallMcpMarketItemResultMarketSource {
  marketItemId?: string;
}

export interface InstallMcpMarketItemResultTemplate {
  appliedTemplateVersion?: string;
  latestTemplateVersion?: string;
  schemaVersion?: string;
  templateInputSchema?: string;
  updateAvailable?: boolean;
}
