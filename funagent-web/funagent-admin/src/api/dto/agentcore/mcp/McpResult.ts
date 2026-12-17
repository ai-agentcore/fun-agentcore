// Generated from AgentCore GetMcpResponseBody.GetMcpResponseBodyData. Do not edit manually.

export interface McpResult {
  addresses?: Array<string>;
  auth?: McpResultAuth;
  createdAt?: string;
  customTags?: Array<string>;
  deploymentConfig?: McpResultDeploymentConfig;
  description?: string;
  endpoint?: string;
  functionName?: string;
  marketSource?: McpResultMarketSource;
  mcpServerConfig?: string;
  mcpServerId?: string;
  name?: string;
  officialTag?: string;
  permissionMode?: string;
  protocol?: string;
  status?: string;
  statusReason?: string;
  swaggerConfig?: string;
  template?: McpResultTemplate;
  type?: string;
  updatedAt?: string;
  url?: string;
  usageActive?: boolean;
}

export interface McpResultAuth {
  codePackage?: McpResultAuthCodePackage;
  directProxy?: McpResultAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<McpResultAuthHttpToMcp>;
}

export interface McpResultAuthCodePackage {
  apiKey?: string;
  headerName?: string;
}

export interface McpResultAuthDirectProxy {
  name?: string;
}

export interface McpResultAuthHttpToMcp {
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface McpResultDeploymentConfig {
  accessControl?: McpResultDeploymentConfigAccessControl;
  agentIdentityConfiguration?: McpResultDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: McpResultDeploymentConfigCodeConfiguration;
  containerConfiguration?: McpResultDeploymentConfigContainerConfiguration;
  hookConfiguration?: McpResultDeploymentConfigHookConfiguration;
  logConfiguration?: McpResultDeploymentConfigLogConfiguration;
  mcpConfiguration?: McpResultDeploymentConfigMcpConfiguration;
  nasConfiguration?: McpResultDeploymentConfigNasConfiguration;
  networkConfiguration?: McpResultDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: McpResultDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: McpResultDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: McpResultDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: McpResultDeploymentConfigRuntimeConfiguration;
}

export interface McpResultDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface McpResultDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface McpResultDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  command?: Array<string>;
  language?: string;
}

export interface McpResultDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface McpResultDeploymentConfigHookConfiguration {
  hooks?: Array<McpResultDeploymentConfigHookConfigurationHooks>;
}

export interface McpResultDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface McpResultDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface McpResultDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface McpResultDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<McpResultDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface McpResultDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface McpResultDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface McpResultDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<McpResultDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface McpResultDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface McpResultDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface McpResultDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface McpResultDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}

export interface McpResultMarketSource {
  marketItemId?: string;
}

export interface McpResultTemplate {
  appliedTemplateVersion?: string;
  latestTemplateVersion?: string;
  schemaVersion?: string;
  templateInputSchema?: string;
  updateAvailable?: boolean;
}
