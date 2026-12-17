import type { AgentCoreMemoryStore } from "../api/agentCoreMemories";
import type { AgentCoreMcpServer } from "../api/agentCoreTools";

export type AgentMemoryUnavailableReason =
  | "store-unavailable"
  | "not-enabled"
  | "ambiguous"
  | "starting"
  | "updating"
  | "stopping"
  | "failed"
  | "inactive"
  | "unknown";

export interface AgentMemoryOption {
  memoryStoreId?: string;
  memoryStoreName: string;
  description?: string;
  mcpName?: string;
  unavailableReason?: AgentMemoryUnavailableReason;
}

/**
 * Match each MemoryStore with its official Memory MCP server.
 *
 * AgentCore associates the two resources through officialTag=MEMORY and a
 * custom tag equal to memoryStoreName. Only a ready, active, one-to-one match
 * may be bound to an Agent.
 */
export function buildAgentMemoryCatalog(
  stores: AgentCoreMemoryStore[],
  services: AgentCoreMcpServer[],
): AgentMemoryOption[] {
  const uniqueStores = [
    ...new Map(stores.map((store) => [store.memoryStoreName, store])).values(),
  ];
  const storeNames = new Set(
    uniqueStores.map((store) => store.memoryStoreName),
  );
  const memoryServices = [
    ...new Map(
      services
        .filter(
          (service) =>
            service.officialTag === "MEMORY" &&
            service.mcpServerId &&
            service.name,
        )
        .map((service) => [service.mcpServerId, service]),
    ).values(),
  ];

  return uniqueStores.map((store) => {
    const matches = memoryServices.filter((service) =>
      service.customTags?.includes(store.memoryStoreName),
    );
    const service = matches.length === 1 ? matches[0] : undefined;
    const ambiguous =
      matches.length > 1 ||
      Boolean(
        service &&
        new Set(service.customTags?.filter((tag) => storeNames.has(tag))).size >
          1,
      );

    let unavailableReason: AgentMemoryUnavailableReason | undefined;
    if (ambiguous) unavailableReason = "ambiguous";
    else if (store.status !== "Ready") unavailableReason = "store-unavailable";
    else if (!service) unavailableReason = "not-enabled";
    else if (service.status === "CREATING") unavailableReason = "starting";
    else if (service.status === "UPDATING") unavailableReason = "updating";
    else if (service.status === "DELETING") unavailableReason = "stopping";
    else if (service.status === "FAILED") unavailableReason = "failed";
    else if (service.usageActive !== true) unavailableReason = "inactive";
    else if (service.status !== "READY") unavailableReason = "unknown";

    return {
      memoryStoreId: store.memoryStoreId,
      memoryStoreName: store.memoryStoreName,
      description: store.description,
      mcpName: ambiguous ? undefined : service?.name,
      unavailableReason,
    };
  });
}
