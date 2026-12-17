// Generated from AgentCore ListMemoriesResponseBody.ListMemoriesResponseBodyItems. Do not edit manually.

export interface MemoryListItemResult {
  content?: MemoryListItemResultContent;
  createdAt?: string;
  memoryId?: string;
  metadata?: Record<string, string>;
  scope?: MemoryListItemResultScope;
  updatedAt?: string;
}

export interface MemoryListItemResultContent {
  text?: string;
}

export interface MemoryListItemResultScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
