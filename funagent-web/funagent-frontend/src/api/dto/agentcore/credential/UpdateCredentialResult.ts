// Generated from AgentCore UpdateCredentialResponseBody.UpdateCredentialResponseBodyData. Do not edit manually.

export interface UpdateCredentialResult {
  createdAt?: string;
  credentialId?: string;
  credentialType?: string;
  description?: string;
  name?: string;
  regionId?: string;
  resourceRefs?: Array<UpdateCredentialResultResourceRefs>;
  resourceScope?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface UpdateCredentialResultResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
