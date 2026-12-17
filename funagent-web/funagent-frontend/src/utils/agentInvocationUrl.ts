import type { AgentCoreAgentDetail } from "../api/agentCoreAgents";

/** Match the AG-UI route used by the backend chat proxy, without requesting endpoint credentials. */
export function agentAguiInvocationUrl(
  endpointUrl: string,
  agent: AgentCoreAgentDetail,
): string | undefined {
  let path = "/ag-ui/agent";
  if (agent.type === "CustomAgent") {
    const protocol = agent.protocol?.find(
      (item) => item.type?.toLowerCase() === "agui",
    );
    if (!protocol) return undefined;
    path = protocol.paths?.find((item) => item.name?.trim())?.name ?? path;
  } else if (agent.type !== "ManagedAgent") {
    return undefined;
  }
  const base = endpointUrl.trim().replace(/\/+$/, "");
  if (!base) return undefined;
  const suffix = path.startsWith("/") ? path : `/${path}`;
  return base.endsWith(suffix) ? base : `${base}${suffix}`;
}
