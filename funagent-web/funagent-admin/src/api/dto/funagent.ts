/** FunAgent unified HTTP response envelope. */
export interface ApiResponse<T = unknown> {
  code: string;
  message?: string;
  data?: T;
  httpStatusCode?: string;
  requestId?: string;
  successResponse?: boolean;
}

/** Stable FunAgent cursor-page contract. */
export interface AgentCorePageResult<T> {
  items?: T[];
  maxResults?: number;
  nextToken?: string;
  totalCount?: number;
}

export type AgentType = "ManagedAgent" | "CustomAgent" | "ExternalAgent";

export interface AgentSummaryResult {
  agentId?: string;
  type?: AgentType;
  name?: string;
  description?: string;
  status?: string;
  latestSpecVersion?: number;
  createMode?: string;
  runtime?: string;
  deployType?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface ListKnowledgeBaseConnectionsParam {
  maxResults?: number;
  nextToken?: string;
  name?: string;
  searchType?: string;
  customTag?: string;
}

export interface KnowledgeBaseConnectionResult {
  mcpServerId?: string;
  name?: string;
  description?: string;
  type?: string;
  status?: string;
  statusReason?: string;
  addresses?: string[];
  endpoint?: string;
  protocol?: string;
  permissionMode?: string;
  officialTag?: string;
  customTags?: string[];
  marketItemId?: string;
  usageActive?: boolean;
  createdAt?: string;
  updatedAt?: string;
}
