// Generated from AgentCore ListCredentialsResponseBody.ListCredentialsResponseBodyItems. Do not edit manually.

export interface CredentialListItemResult {
  boundAgentsCounts?: number;
  createdAt?: string;
  credentialId?: string;
  credentialType?: string;
  description?: string;
  name?: string;
  regionId?: string;
  resourceRefs?: Array<CredentialListItemResultResourceRefs>;
  resourceScope?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CredentialListItemResultResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
