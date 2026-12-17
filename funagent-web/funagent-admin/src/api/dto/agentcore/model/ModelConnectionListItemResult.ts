// Generated from AgentCore ListModelConnectionsResponseBody.ListModelConnectionsResponseBodyItems. Do not edit manually.

export interface ModelConnectionListItemResult {
  apiKeyCount?: number;
  connectionId?: string;
  createdAt?: string;
  credentialConfigured?: boolean;
  description?: string;
  endpoint?: string;
  models?: Array<ModelConnectionListItemResultModels>;
  name?: string;
  protocol?: string;
  providerType?: string;
  status?: string;
  statusReason?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ModelConnectionListItemResultModels {
  modelId?: string;
  modelName?: string;
}
