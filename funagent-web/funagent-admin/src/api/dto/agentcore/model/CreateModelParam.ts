// Generated from AgentCore CreateModelRequest.CreateModelRequestBody. Do not edit manually.

export interface CreateModelParam {
  capabilities?: CreateModelParamCapabilities;
  connectionId?: string;
  contextSize?: number;
  description?: string;
  maxTokens?: number;
  modelName?: string;
}

export interface CreateModelParamCapabilities {
  audio?: boolean;
  document?: boolean;
  multiToolCall?: boolean;
  reasoning?: boolean;
  streamToolCall?: boolean;
  toolCall?: boolean;
  video?: boolean;
  vision?: boolean;
}
