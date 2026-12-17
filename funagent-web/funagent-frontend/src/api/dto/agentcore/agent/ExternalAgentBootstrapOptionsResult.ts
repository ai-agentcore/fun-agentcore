// Generated from AgentCore GetExternalAgentBootstrapOptionsResponseBody.GetExternalAgentBootstrapOptionsResponseBodyData. Do not edit manually.

export interface ExternalAgentBootstrapOptionsResult {
  agentId?: string;
  networkOptions?: Array<ExternalAgentBootstrapOptionsResultNetworkOptions>;
  workspaceId?: string;
}

export interface ExternalAgentBootstrapOptionsResultNetworkOptions {
  available?: boolean;
  networkType?: string;
}
