// Generated from AgentCore GetMemoryResponseBody.GetMemoryResponseBodyData. Do not edit manually.

export interface MemoryResult {
  content?: MemoryResultContent;
  createdAt?: string;
  memoryId?: string;
  metadata?: Record<string, string>;
  scope?: MemoryResultScope;
  updatedAt?: string;
}

export interface MemoryResultContent {
  text?: string;
}

export interface MemoryResultScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
