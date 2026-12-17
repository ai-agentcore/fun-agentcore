// Generated from AgentCore UpdateCredentialRequest.UpdateCredentialRequestBody. Do not edit manually.

export interface UpdateCredentialParam {
  credentialMetadata?: string;
  description?: string;
  resourceRefs?: Array<UpdateCredentialParamResourceRefs>;
  resourceScope?: string;
}

export interface UpdateCredentialParamResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
