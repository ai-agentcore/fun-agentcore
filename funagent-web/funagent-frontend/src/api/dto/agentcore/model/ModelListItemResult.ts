// Generated from AgentCore ListModelsResponseBody.ListModelsResponseBodyItems. Do not edit manually.

export interface ModelListItemResult {
  capabilities?: ModelListItemResultCapabilities;
  connectionId?: string;
  contextSize?: number;
  createdAt?: string;
  description?: string;
  maxTokens?: number;
  modelId?: string;
  modelName?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ModelListItemResultCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
