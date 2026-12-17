import type { ManagedAgentResult } from "../api/dto/agentcore";
import { useCallback, useEffect, useState } from "react";
import { getAgentCoreAgent, listAgentCoreAgents } from "../api/agentCoreAgents";
import {
  findAgentCoreServiceEndpoint,
  listAgentCoreServiceEndpoints,
  resolveAgentCoreServiceEndpointUrl,
} from "../api/agentCoreServiceEndpoints";
import { agentAguiInvocationUrl } from "../utils/agentInvocationUrl";
import { useScopedRequestGuard } from "./useScopedRequestGuard";

interface InvocationEndpoint {
  publicUrl?: string;
  aguiUrl?: string;
  sessionHeaderName?: string;
  promptVariables?: ManagedAgentResult["promptVariables"];
}

export function useAgentInvocationEndpoint(
  workspaceId: string,
  agentId: string,
) {
  const [endpoint, setEndpoint] = useState<InvocationEndpoint>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const beginRequest = useScopedRequestGuard(`${workspaceId}:${agentId}`);

  const load = useCallback(async () => {
    const isCurrent = beginRequest();
    setLoading(true);
    setEndpoint({});
    setError("");
    try {
      const [agents, endpoints] = await Promise.all([
        listAgentCoreAgents(workspaceId),
        listAgentCoreServiceEndpoints(workspaceId, agentId),
      ]);
      if (!isCurrent()) return;
      const serviceEndpoint = findAgentCoreServiceEndpoint(endpoints, agentId);
      const publicUrl =
        serviceEndpoint &&
        resolveAgentCoreServiceEndpointUrl({
          ...serviceEndpoint,
          accessUrls: serviceEndpoint.accessUrls?.filter(
            (address) => address.accessType?.toUpperCase() === "INTERNET",
          ),
        });
      setEndpoint({ publicUrl });
      const summary = agents.find((agent) => agent.agentId === agentId);
      if (!summary || summary.type === "ExternalAgent") return;
      const detail = await getAgentCoreAgent(
        workspaceId,
        summary.type,
        agentId,
      );
      if (!isCurrent() || detail.type === "ExternalAgent") return;
      const policy = detail.runtime?.sessionPolicy;
      const sessionHeaderName =
        policy?.type?.toUpperCase() === "ISOLATED_HEADER_FIELD"
          ? policy.headerName?.trim()
          : undefined;
      setEndpoint({
        publicUrl,
        promptVariables:
          detail.type === "ManagedAgent" ? detail.promptVariables : undefined,
        aguiUrl: publicUrl
          ? agentAguiInvocationUrl(publicUrl, detail)
          : undefined,
        sessionHeaderName,
      });
    } catch (reason) {
      if (isCurrent())
        setError(reason instanceof Error ? reason.message : "加载调用地址失败");
    } finally {
      if (isCurrent()) setLoading(false);
    }
  }, [agentId, beginRequest, workspaceId]);

  useEffect(() => {
    void load();
  }, [load]);

  return { ...endpoint, loading, error, reload: load };
}
