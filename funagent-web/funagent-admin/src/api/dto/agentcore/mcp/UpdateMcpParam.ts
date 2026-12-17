// Generated from AgentCore UpdateMcpRequest.UpdateMcpRequestBody. Do not edit manually.

export interface UpdateMcpParam {
  addresses?: Array<string>;
  auth?: UpdateMcpParamAuth;
  customTags?: Array<string>;
  deploymentConfig?: UpdateMcpParamDeploymentConfig;
  description?: string;
  permissionMode?: string;
  swaggerConfig?: string;
}

export interface UpdateMcpParamAuth {
  codePackage?: UpdateMcpParamAuthCodePackage;
  directProxy?: UpdateMcpParamAuthDirectProxy;
  enabled?: boolean;
  httpToMcp?: Array<UpdateMcpParamAuthHttpToMcp>;
}

export interface UpdateMcpParamAuthCodePackage {
  apiKey?: string;
  headerName?: string;
}

export interface UpdateMcpParamAuthDirectProxy {
  name?: string;
  value?: string;
}

export interface UpdateMcpParamAuthHttpToMcp {
  credential?: string;
  id?: string;
  name?: string;
  position?: string;
  type?: string;
}

export interface UpdateMcpParamDeploymentConfig {
  accessControl?: UpdateMcpParamDeploymentConfigAccessControl;
  agentIdentityConfiguration?: UpdateMcpParamDeploymentConfigAgentIdentityConfiguration;
  artifactType?: string;
  codeConfiguration?: UpdateMcpParamDeploymentConfigCodeConfiguration;
  containerConfiguration?: UpdateMcpParamDeploymentConfigContainerConfiguration;
  hookConfiguration?: UpdateMcpParamDeploymentConfigHookConfiguration;
  logConfiguration?: UpdateMcpParamDeploymentConfigLogConfiguration;
  mcpConfiguration?: UpdateMcpParamDeploymentConfigMcpConfiguration;
  nasConfiguration?: UpdateMcpParamDeploymentConfigNasConfiguration;
  networkConfiguration?: UpdateMcpParamDeploymentConfigNetworkConfiguration;
  ossMountConfiguration?: UpdateMcpParamDeploymentConfigOssMountConfiguration;
  parameterTransformConfiguration?: UpdateMcpParamDeploymentConfigParameterTransformConfiguration;
  proxyConfiguration?: UpdateMcpParamDeploymentConfigProxyConfiguration;
  runtimeConfiguration?: UpdateMcpParamDeploymentConfigRuntimeConfiguration;
}

export interface UpdateMcpParamDeploymentConfigAccessControl {
  credentialId?: string;
  enabled?: boolean;
  mode?: string;
}

export interface UpdateMcpParamDeploymentConfigAgentIdentityConfiguration {
  authorizationEnabled?: boolean;
  credentialProviderArn?: string;
  credentialProviderType?: string;
  enabled?: boolean;
}

export interface UpdateMcpParamDeploymentConfigCodeConfiguration {
  codePackageToken?: string;
  command?: Array<string>;
  language?: string;
}

export interface UpdateMcpParamDeploymentConfigContainerConfiguration {
  acrInstanceId?: string;
  command?: Array<string>;
  entrypoint?: Array<string>;
  image?: string;
  imageRegistryType?: string;
  mcpRuntimeMode?: string;
  sourceType?: string;
}

export interface UpdateMcpParamDeploymentConfigHookConfiguration {
  hooks?: Array<UpdateMcpParamDeploymentConfigHookConfigurationHooks>;
}

export interface UpdateMcpParamDeploymentConfigHookConfigurationHooks {
  apiVersion?: string;
  description?: string;
  enabled?: boolean;
  event?: string;
  headers?: Record<string, string>;
  timeout?: number;
  url?: string;
}

export interface UpdateMcpParamDeploymentConfigLogConfiguration {
  enableInstanceMetrics?: boolean;
  enableRequestMetrics?: boolean;
  logBeginRule?: string;
  logstore?: string;
  project?: string;
}

export interface UpdateMcpParamDeploymentConfigMcpConfiguration {
  endpointPath?: string;
  sessionConcurrencyPerInstance?: number;
  sessionIdleTimeoutSeconds?: number;
  sessionMaxLifetimeSeconds?: number;
}

export interface UpdateMcpParamDeploymentConfigNasConfiguration {
  groupId?: number;
  mountPoints?: Array<UpdateMcpParamDeploymentConfigNasConfigurationMountPoints>;
  userId?: number;
}

export interface UpdateMcpParamDeploymentConfigNasConfigurationMountPoints {
  enableTls?: boolean;
  mountDir?: string;
  serverAddr?: string;
}

export interface UpdateMcpParamDeploymentConfigNetworkConfiguration {
  networkMode?: string;
  securityGroupId?: string;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}

export interface UpdateMcpParamDeploymentConfigOssMountConfiguration {
  mountPoints?: Array<UpdateMcpParamDeploymentConfigOssMountConfigurationMountPoints>;
}

export interface UpdateMcpParamDeploymentConfigOssMountConfigurationMountPoints {
  bucketName?: string;
  bucketPath?: string;
  endpoint?: string;
  mountDir?: string;
  readOnly?: boolean;
}

export interface UpdateMcpParamDeploymentConfigParameterTransformConfiguration {
  enabled?: boolean;
  ruleSetId?: string;
  version?: string;
}

export interface UpdateMcpParamDeploymentConfigProxyConfiguration {
  enabled?: boolean;
}

export interface UpdateMcpParamDeploymentConfigRuntimeConfiguration {
  cpu?: number;
  diskSize?: number;
  environmentVariables?: Record<string, string>;
  executionRoleArn?: string;
  instanceConcurrency?: number;
  memory?: number;
  port?: number;
  timeout?: number;
}
