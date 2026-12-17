import type { AgentCoreNetworkInput } from "../api/agentCoreAgents";
import type { WorkspaceDetailResult } from "../api/workspaces";

export function workspaceVpcAccess(
  workspace: WorkspaceDetailResult | null | undefined,
  loading = false,
) {
  if (loading) return { enabled: false, reason: "正在读取工作空间网络配置。" };
  if (!workspace) {
    return {
      enabled: false,
      reason: "暂未获取到工作空间网络配置，请刷新后重试。",
    };
  }
  const vpc = workspace.networkConfiguration?.vpc;
  const enabled = vpc?.enabled === true && Boolean(vpc.vpcId?.trim());
  return {
    enabled,
    reason: enabled ? undefined : "当前工作空间未绑定 VPC，无法开启 VPC 访问。",
  };
}

/** Apply the same constraint to both the visible switch and the submitted DTO. */
export function agentNetworkForWorkspace(
  network: AgentCoreNetworkInput,
  vpcEnabled: boolean,
): AgentCoreNetworkInput {
  return vpcEnabled ? network : { ...network, accessVpc: { enabled: false } };
}
