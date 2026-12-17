// Generated from AgentCore CreateMcpResponseBody.CreateMcpResponseBodyData. Do not edit manually.

export interface CreateMcpResult {
  addresses?: Array<string>;
  auth?: CreateMcpResultAuth;
  customTags?: Array<string>;
  deploymentConfig?: CreateMcpResultDeploymentConfig;
  description?: string;
  endpoint?: string;
  functionName?: string;
  marketSource?: CreateMcpResultMarketSource;
  mcpServerConfig?: string;
  mcpServerId?: string;
  name?: string;
  officialTag?: string;
  permissionMode?: string;
  protocol?: string;
  status?: string;
  statusReason?: string;
  swaggerConfig?: string;
  template?: CreateMcpResultTemplate;
  type?: string;
  usageActive?: boolean;
}

export interface CreateMcpResultAuth {
  codePackage?: CreateMcpResultAuthCodePackage;
  directProxy?: CreateMcpResultAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<CreateMcpResultAuthHttpToMcp>;
}

export interface CreateMcpResultAuthCodePackage {
  apiKey?: string;
  headerName?: string;
}

export interface CreateMcpResultAuthDirectProxy {
  name?: string;
}

export interface CreateMcpResultAuthHttpToMcp {
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface CreateMcpResultDeploymentConfig {
  accessControl?: CreateMcpResultDeploymentConfigAccessControl;
  agentIdentityConfiguration?: CreateMcpResultDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: CreateMcpResultDeploymentConfigCodeConfiguration;
  containerConfiguration?: CreateMcpResultDeploymentConfigContainerConfiguration;
  hookConfiguration?: CreateMcpResultDeploymentConfigHookConfiguration;
  logConfiguration?: CreateMcpResultDeploymentConfigLogConfiguration;
  mcpConfiguration?: CreateMcpResultDeploymentConfigMcpConfiguration;
  nasConfiguration?: CreateMcpResultDeploymentConfigNasConfiguration;
  networkConfiguration?: CreateMcpResultDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: CreateMcpResultDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: CreateMcpResultDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: CreateMcpResultDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: CreateMcpResultDeploymentConfigRuntimeConfiguration;
}

export interface CreateMcpResultDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface CreateMcpResultDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface CreateMcpResultDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  command?: Array<string>;
  language?: string;
}

export interface CreateMcpResultDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface CreateMcpResultDeploymentConfigHookConfiguration {
  hooks?: Array<CreateMcpResultDeploymentConfigHookConfigurationHooks>;
}

export interface CreateMcpResultDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface CreateMcpResultDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface CreateMcpResultDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface CreateMcpResultDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<CreateMcpResultDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface CreateMcpResultDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface CreateMcpResultDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface CreateMcpResultDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<CreateMcpResultDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface CreateMcpResultDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface CreateMcpResultDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface CreateMcpResultDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface CreateMcpResultDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}

export interface CreateMcpResultMarketSource {
  marketItemId?: string;
}

export interface CreateMcpResultTemplate {
  appliedTemplateVersion?: string;
  latestTemplateVersion?: string;
  schemaVersion?: string;
  templateInputSchema?: string;
  updateAvailable?: boolean;
}
