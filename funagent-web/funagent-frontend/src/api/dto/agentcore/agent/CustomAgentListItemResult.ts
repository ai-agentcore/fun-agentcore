// Generated from AgentCore ListCustomAgentsResponseBody.ListCustomAgentsResponseBodyItems. Do not edit manually.

export interface CustomAgentListItemResult {
  accessMode?: string;
  accessScope?: string;
  agentId?: string;
  artifact?: CustomAgentListItemResultArtifact;
  codePackageInfo?: CustomAgentListItemResultCodePackageInfo;
  createMode?: string;
  createdAt?: string;
  deployType?: string;
  description?: string;
  latestSpecVersion?: number;
  name?: string;
  protocol?: Array<CustomAgentListItemResultProtocol>;
  runtime?: string;
  status?: string;
  updatedAt?: string;
  workspaceId?: string;
}

export interface CustomAgentListItemResultArtifact {
  code?: CustomAgentListItemResultArtifactCode;
  container?: CustomAgentListItemResultArtifactContainer;
  port?: number;
}

export interface CustomAgentListItemResultArtifactCode {
  entrypoint?: string;
  languageRuntime?: string;
  sourceUri?: string;
}

export interface CustomAgentListItemResultArtifactContainer {
  entrypoint?: string;
  instanceId?: string;
  namespace?: string;
  repo?: string;
  tag?: string;
  type?: string;
}

export interface CustomAgentListItemResultCodePackageInfo {
  crc64?: string;
  etag?: string;
  fileName?: string;
  fileSize?: number;
  format?: string;
}

export interface CustomAgentListItemResultProtocol {
  headers?: Record<string, string>;
  paths?: Array<CustomAgentListItemResultProtocolPaths>;
  type?: string;
}

export interface CustomAgentListItemResultProtocolPaths {
  description?: string;
  name?: string;
}
