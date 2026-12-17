// Generated from AgentCore GetWorkspaceResponseBody.GetWorkspaceResponseBodyData. Do not edit manually.

export interface WorkspaceResult {
  authorizationStatus?: string;
  bucketName?: string;
  createTime?: string;
  name?: string;
  networkConfiguration?: WorkspaceResultNetworkConfiguration;
  regionId?: string;
  status?: string;
  statusReason?: string;
  storageType?: string;
  tenantId?: string;
  workspaceId?: string;
}

export interface WorkspaceResultNetworkConfiguration {
  privateIngressEnabled?: boolean;
  publicEgressEnabled?: boolean;
  publicEgressIp?: string;
  publicIngressEnabled?: boolean;
  vpc?: WorkspaceResultNetworkConfigurationVpc;
}

export interface WorkspaceResultNetworkConfigurationVpc {
  enabled?: boolean;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}
