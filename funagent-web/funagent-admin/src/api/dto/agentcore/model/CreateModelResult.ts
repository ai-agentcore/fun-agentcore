// Generated from AgentCore CreateModelResponseBody.CreateModelResponseBodyData. Do not edit manually.

export interface CreateModelResult {
  capabilities?: CreateModelResultCapabilities;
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

export interface CreateModelResultCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
