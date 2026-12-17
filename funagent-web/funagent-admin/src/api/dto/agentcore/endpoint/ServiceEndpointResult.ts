// Generated from AgentCore GetServiceEndpointResponseBody.GetServiceEndpointResponseBodyData. Do not edit manually.

export interface ServiceEndpointResult {
  accessUrls?: Array<ServiceEndpointResultAccessUrls>;
  authentication?: ServiceEndpointResultAuthentication;
  createdAt?: string;
  endpointType?: string;
  name?: string;
  regionId?: string;
  serviceEndpointId?: string;
  status?: string;
  statusReason?: string;
  target?: ServiceEndpointResultTarget;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ServiceEndpointResultAccessUrls {
  accessType?: string;
  status?: string;
  statusReason?: string;
  url?: string;
}

export interface ServiceEndpointResultAuthentication {
  type?: string;
}

export interface ServiceEndpointResultTarget {
  agentId?: string;
  agentVersion?: string;
  collaborationComponent?: string;
  resourceBindingId?: string;
  targetType?: string;
}
