// Generated from AgentCore ListManagedAgentsResponseBody.ListManagedAgentsResponseBodyItems. Do not edit manually.

export interface ManagedAgentListItemResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  harness?: ManagedAgentListItemResultHarness;
  latestSpecVersion?: number;
  name?: string;
  runtime?: string;
  status?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface ManagedAgentListItemResultHarness {
  configuration?: ManagedAgentListItemResultHarnessConfiguration;
  type?: string;
}

export interface ManagedAgentListItemResultHarnessConfiguration {
  connectorServiceAccountKey?: string;
  connectorServiceAccountName?: string;
}
