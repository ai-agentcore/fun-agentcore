// Generated from AgentCore SearchMemoriesResponseBody.SearchMemoriesResponseBodyData. Do not edit manually.

export interface SearchMemoriesResult {
  memories?: Array<SearchMemoriesResultMemories>;
}

export interface SearchMemoriesResultMemories {
  memory?: SearchMemoriesResultMemoriesMemory;
  score?: number;
  similarity?: number;
}

export interface SearchMemoriesResultMemoriesMemory {
  content?: SearchMemoriesResultMemoriesMemoryContent;
  createdAt?: string;
  memoryId?: string;
  metadata?: Record<string, string>;
  scope?: SearchMemoriesResultMemoriesMemoryScope;
  updatedAt?: string;
}

export interface SearchMemoriesResultMemoriesMemoryContent {
  text?: string;
}

export interface SearchMemoriesResultMemoriesMemoryScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
