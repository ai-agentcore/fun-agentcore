// Generated from AgentCore CreateExternalAgentBootstrapTokenResponseBody.CreateExternalAgentBootstrapTokenResponseBodyData. Do not edit manually.

export interface CreateExternalAgentBootstrapTokenResult {
  agentId?: string;
  bootstrapToken?: string;
  cms?: CreateExternalAgentBootstrapTokenResultCms;
  networkType?: string;
  tokenFingerprint?: string;
  workspaceId?: string;
}

export interface CreateExternalAgentBootstrapTokenResultCms {
  endpoint?: string;
  licenseKey?: string;
  workspace?: string;
}
