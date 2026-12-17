// Generated from AgentCore SearchMemoriesRequest.SearchMemoriesRequestBody. Do not edit manually.

export interface SearchMemoriesParam {
  enableRerank?: boolean;
  metadata?: Record<string, string>;
  minScore?: number;
  minSimilarity?: number;
  query?: string;
  scope?: SearchMemoriesParamScope;
  topK?: number;
}

export interface SearchMemoriesParamScope {
  agentId?: string;
  sessionId?: string;
  userId?: string;
}
