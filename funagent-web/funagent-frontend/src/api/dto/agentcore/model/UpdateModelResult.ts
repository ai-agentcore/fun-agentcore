// Generated from AgentCore UpdateModelResponseBody.UpdateModelResponseBodyData. Do not edit manually.

export interface UpdateModelResult {
  capabilities?: UpdateModelResultCapabilities;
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

export interface UpdateModelResultCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
