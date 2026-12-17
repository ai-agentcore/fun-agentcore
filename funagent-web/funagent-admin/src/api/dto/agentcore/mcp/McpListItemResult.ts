// Generated from AgentCore ListMcpsResponseBody.ListMcpsResponseBodyItems. Do not edit manually.

export interface McpListItemResult {
  addresses?: Array<string>;
  auth?: McpListItemResultAuth;
  createdAt?: string;
  customTags?: Array<string>;
  deploymentConfig?: McpListItemResultDeploymentConfig;
  description?: string;
  endpoint?: string;
  functionName?: string;
  marketSource?: McpListItemResultMarketSource;
  mcpServerId?: string;
  name?: string;
  officialTag?: string;
  permissionMode?: string;
  protocol?: string;
  status?: string;
  statusReason?: string;
  swaggerConfig?: string;
  type?: string;
  updatedAt?: string;
  usageActive?: boolean;
}

export interface McpListItemResultAuth {
  codePackage?: McpListItemResultAuthCodePackage;
  directProxy?: McpListItemResultAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<McpListItemResultAuthHttpToMcp>;
}

export interface McpListItemResultAuthCodePackage {
  apiKey?: string;
  headerName?: string;
}

export interface McpListItemResultAuthDirectProxy {
  name?: string;
}

export interface McpListItemResultAuthHttpToMcp {
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface McpListItemResultDeploymentConfig {
  accessControl?: McpListItemResultDeploymentConfigAccessControl;
  agentIdentityConfiguration?: McpListItemResultDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: McpListItemResultDeploymentConfigCodeConfiguration;
  containerConfiguration?: McpListItemResultDeploymentConfigContainerConfiguration;
  hookConfiguration?: McpListItemResultDeploymentConfigHookConfiguration;
  logConfiguration?: McpListItemResultDeploymentConfigLogConfiguration;
  mcpConfiguration?: McpListItemResultDeploymentConfigMcpConfiguration;
  nasConfiguration?: McpListItemResultDeploymentConfigNasConfiguration;
  networkConfiguration?: McpListItemResultDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: McpListItemResultDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: McpListItemResultDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: McpListItemResultDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: McpListItemResultDeploymentConfigRuntimeConfiguration;
}

export interface McpListItemResultDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface McpListItemResultDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface McpListItemResultDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  command?: Array<string>;
  language?: string;
}

export interface McpListItemResultDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface McpListItemResultDeploymentConfigHookConfiguration {
  hooks?: Array<McpListItemResultDeploymentConfigHookConfigurationHooks>;
}

export interface McpListItemResultDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface McpListItemResultDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface McpListItemResultDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface McpListItemResultDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<McpListItemResultDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface McpListItemResultDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface McpListItemResultDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface McpListItemResultDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<McpListItemResultDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface McpListItemResultDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface McpListItemResultDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface McpListItemResultDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface McpListItemResultDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}

export interface McpListItemResultMarketSource {
  marketItemId?: string;
}
