// Generated from AgentCore UpdateMemoryResponseBody.UpdateMemoryResponseBodyData. Do not edit manually.

export interface UpdateMemoryResult {
  content?: UpdateMemoryResultContent;
  createdAt?: string;
  memoryId?: string;
  metadata?: Record<string, string>;
  scope?: UpdateMemoryResultScope;
  updatedAt?: string;
}

export interface UpdateMemoryResultContent {
  text?: string;
}

export interface UpdateMemoryResultScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
