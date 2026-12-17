// Generated from AgentCore ListMcpMarketItemsResponseBody.ListMcpMarketItemsResponseBodyItems. Do not edit manually.

export interface McpMarketItemResult {
  category?: string;
  description?: string;
  displayMetadata?: Record<string, unknown>;
  i18n?: Record<string, McpMarketItemResultItemsI18nValue>;
  iconUrl?: string;
  installCount?: number;
  marketItemId?: string;
  mcpType?: string;
  name?: string;
  officialTag?: string;
  protocol?: string;
  readme?: string;
  schemaVersion?: string;
  templateInputSchema?: string;
  templateVersion?: string;
}

export interface McpMarketItemResultItemsI18nValue {
  description?: string;
  name?: string;
  readme?: string;
}
