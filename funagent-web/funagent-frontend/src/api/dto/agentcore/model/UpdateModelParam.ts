// Generated from AgentCore UpdateModelRequest.UpdateModelRequestBody. Do not edit manually.

export interface UpdateModelParam {
  capabilities?: UpdateModelParamCapabilities;
  contextSize?: number;
  description?: string;
  maxTokens?: number;
}

export interface UpdateModelParamCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
