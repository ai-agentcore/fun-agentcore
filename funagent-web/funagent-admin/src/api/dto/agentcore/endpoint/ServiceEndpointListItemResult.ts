// Generated from AgentCore ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItems. Do not edit manually.

export interface ServiceEndpointListItemResult {
  accessUrls?: Array<ServiceEndpointListItemResultAccessUrls>;
  authentication?: ServiceEndpointListItemResultAuthentication;
  createdAt?: string;
  endpointType?: string;
  name?: string;
  regionId?: string;
  serviceEndpointId?: string;
  status?: string;
  statusReason?: string;
  target?: ServiceEndpointListItemResultTarget;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ServiceEndpointListItemResultAccessUrls {
  accessType?: string;
  status?: string;
  statusReason?: string;
  url?: string;
}

export interface ServiceEndpointListItemResultAuthentication {
  type?: string;
}

export interface ServiceEndpointListItemResultTarget {
  agentId?: string;
  agentVersion?: string;
  collaborationComponent?: string;
  resourceBindingId?: string;
  targetType?: string;
}
