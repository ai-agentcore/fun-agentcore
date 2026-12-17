// Generated from AgentCore GetModelResponseBody.GetModelResponseBodyData. Do not edit manually.

export interface ModelResult {
  capabilities?: ModelResultCapabilities;
  connectionId?: string;
  contextSize?: number;
  createdAt?: string;
  description?: string;
  maxTokens?: number;
  modelId?: string;
  modelName?: string;
  regionId?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ModelResultCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
