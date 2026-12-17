// Generated from AgentCore CreateCredentialRequest.CreateCredentialRequestBody. Do not edit manually.

export interface CreateCredentialParam {
  credentialMetadata?: string;
  credentialType?: string;
  description?: string;
  name?: string;
  resourceRefs?: Array<CreateCredentialParamResourceRefs>;
  resourceScope?: string;
}

export interface CreateCredentialParamResourceRefs {
  resourceId?: string;
  resourceName?: string;
  resourceType?: string;
}
