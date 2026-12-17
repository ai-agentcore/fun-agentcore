// Generated from AgentCore AddMemoriesRequest.AddMemoriesRequestBody. Do not edit manually.

export interface AddMemoriesParam {
  messages?: Array<AddMemoriesParamMessages>;
  metadata?: Record<string, string>;
  referenceTime?: string;
  scope?: AddMemoriesParamScope;
  sync?: boolean;
  text?: string;
}

export interface AddMemoriesParamMessages {
  content?: string;
  role?: string;
}

export interface AddMemoriesParamScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
