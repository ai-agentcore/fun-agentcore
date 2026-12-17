// Generated from AgentCore GetCredentialResponseBody.GetCredentialResponseBodyData. Do not edit manually.

export interface CredentialResult {
  boundAgents?: Array<CredentialResultBoundAgents>;
  createdAt?: string;
  credentialId?: string;
  credentialType?: string;
  description?: string;
  name?: string;
  regionId?: string;
  resourceRefs?: Array<CredentialResultResourceRefs>;
  resourceScope?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CredentialResultBoundAgents {
  agentId?: string;
  agentName?: string;
}

export interface CredentialResultResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
