// Generated from AgentCore ListWorkspacesResponseBody.ListWorkspacesResponseBodyItems. Do not edit manually.

export interface WorkspaceListItemResult {
  createTime?: string;
  name?: string;
  networkConfiguration?: WorkspaceListItemResultNetworkConfiguration;
  regionId?: string;
  status?: string;
  tenantId?: string;
  workspaceId?: string;
}

export interface WorkspaceListItemResultNetworkConfiguration {
  publicEgressEnabled?: boolean;
  publicIngressEnabled?: boolean;
  vpc?: WorkspaceListItemResultNetworkConfigurationVpc;
}

export interface WorkspaceListItemResultNetworkConfigurationVpc {
  enabled?: boolean;
  vSwitchIds?: Array<string>;
  vpcId?: string;
}
