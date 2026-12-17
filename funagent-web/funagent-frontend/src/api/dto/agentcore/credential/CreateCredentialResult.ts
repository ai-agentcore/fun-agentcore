// Generated from AgentCore CreateCredentialResponseBody.CreateCredentialResponseBodyData. Do not edit manually.

export interface CreateCredentialResult {
  createdAt?: string;
  credentialId?: string;
  credentialType?: string;
  description?: string;
  name?: string;
  regionId?: string;
  resourceRefs?: Array<CreateCredentialResultResourceRefs>;
  resourceScope?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CreateCredentialResultResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
